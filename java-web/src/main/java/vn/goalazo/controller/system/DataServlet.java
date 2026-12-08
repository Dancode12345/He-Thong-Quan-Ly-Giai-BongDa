package vn.goalazo.controller.system;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.*;
import jakarta.servlet.http.*;
import vn.goalazo.dao.system.DataDao;
import vn.goalazo.security.SessionAuth;
import vn.goalazo.service.system.CsvData;
import java.io.*;
import java.sql.SQLException;
import java.util.*;

@WebServlet({"/manage/data","/manage/export"})
@MultipartConfig(maxFileSize=262144,maxRequestSize=278528)
public final class DataServlet extends HttpServlet {
    private final DataDao dao=new DataDao();
    private boolean admin(HttpServletRequest req,HttpServletResponse res)throws IOException{
        var v=SessionAuth.current(req);if(v==null||!v.isSuperAdmin()){res.sendError(403);return false;}return true;
    }
    private void page(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            req.setAttribute("jobs",dao.jobs(SessionAuth.current(req)));
            req.setAttribute("title","Nhập và xuất dữ liệu");req.setAttribute("pagePath","/manage/data");
            req.getRequestDispatcher("/WEB-INF/views/system/data.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
        catch(SQLException e){getServletContext().log("Data page SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        if(!admin(req,res))return;
        if("/manage/data".equals(req.getServletPath())){page(req,res);return;}
        try{
            String type=req.getParameter("type");
            DataDao.Export data;
            if("1".equals(req.getParameter("template"))){
                List<String> header=DataDao.template(type);
                List<String> sample="venues".equals(type)?List.of("Sân mẫu","Địa chỉ mẫu","Phường mẫu","Cỏ nhân tạo","06:00","22:00","1"):List.of("Giải bóng đá mẫu","Ban tổ chức mẫu","Dữ liệu minh họa");
                data=new DataDao.Export(header,List.of(sample));
            }else data=dao.export(SessionAuth.current(req),type,req.getRemoteAddr());
            res.setContentType("text/csv;charset=UTF-8");
            res.setHeader("Content-Disposition","attachment; filename=\"goalazo-"+type+("1".equals(req.getParameter("template"))?"-template":"")+".csv\"");
            res.setHeader("Cache-Control","no-store");
            var writer=res.getWriter();writer.write('\uFEFF');writer.write(CsvData.line(data.header()));
            for(var row:data.rows())writer.write(CsvData.line(row));
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.sendError(400);}
        catch(SQLException e){getServletContext().log("Export SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        if(!admin(req,res))return;
        if(!"/manage/data".equals(req.getServletPath())){res.sendError(405);return;}
        Part part=null;
        try{
            part=req.getPart("file");
            if(part==null||part.getSize()==0||part.getSubmittedFileName()==null||!part.getSubmittedFileName().toLowerCase(Locale.ROOT).endsWith(".csv"))throw new IllegalArgumentException("Chọn tệp .csv UTF-8 đúng mẫu.");
            try(InputStream in=part.getInputStream()){dao.importFile(SessionAuth.current(req),req.getParameter("type"),part.getSubmittedFileName(),in,req.getRemoteAddr());}
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/data?saved=1");
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.setStatus(400);req.setAttribute("error",e.getMessage());page(req,res);}
        catch(IllegalStateException e){res.sendError(413);}
        catch(SQLException e){getServletContext().log("CSV import SQLState="+e.getSQLState());res.setStatus(409);req.setAttribute("error","Không nhập được. Kiểm tra trùng dữ liệu hoặc ràng buộc. Không có dòng nào được nhập từ lô lỗi.");page(req,res);}
        finally{if(part!=null)part.delete();}
    }
}
