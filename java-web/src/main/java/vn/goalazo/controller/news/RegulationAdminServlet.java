package vn.goalazo.controller.news;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.news.RegulationDao;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.model.news.Regulation;
import vn.goalazo.security.*;
import vn.goalazo.service.SeasonSelection;
import vn.goalazo.service.news.*;

@WebServlet("/manage/content/regulations")
public final class RegulationAdminServlet extends HttpServlet {
    private final RegulationDao dao=new RegulationDao();

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            Viewer actor=SessionAuth.current(req);
            var seasons=ContentAccess.seasons(actor);
            Long season=SeasonSelection.select(req.getParameter("season"),seasons);
            req.setAttribute("availableSeasons",seasons);
            req.setAttribute("selectedSeason",season);
            req.setAttribute("title","Quản lý điều lệ");
            req.setAttribute("pagePath","/manage/content");
            String keyword=req.getParameter("keyword");
            if(keyword!=null&&keyword.length()>255)throw new IllegalArgumentException("Từ khóa quá dài.");
            req.setAttribute("keyword",keyword);
            if(season!=null){
                req.setAttribute("regulationList",dao.findBySeason(season,keyword));
                String raw=req.getParameter("editId");
                if(raw!=null&&!raw.isBlank()){
                    try(Connection c=Database.open()){
                        ContentAccess.require(c,actor,season,false);
                        Regulation item=dao.findById(c,season,ContentAccess.id(raw));
                        if(item==null){res.sendError(404);return;}
                        if("published".equals(item.getStatus())){res.sendError(409,"Tạo phiên bản mới để thay đổi điều lệ đã công bố.");return;}
                        req.setAttribute("editRegulation",item);
                    }
                }
            }
            req.getRequestDispatcher("/WEB-INF/views/news/regulations-manage.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
         catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}
         catch(SQLException e){getServletContext().log("Content read SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        long season;
        try{
            Viewer actor=SessionAuth.current(req);
            if(actor==null||!actor.isOrganizer())throw new SecurityException();
            season=ContentAccess.id(req.getParameter("seasonId"));
            String action=req.getParameter("action"),status=ContentAccess.status(req.getParameter("status"));
            try(Connection c=Database.open()){
                c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
                try{
                    ContentAccess.require(c,actor,season,"published".equals(status));
                    String raw=req.getParameter("regulationId");
                    Long key=raw==null||raw.isBlank()?null:ContentAccess.id(raw);
                    Regulation old=key==null?null:dao.findById(c,season,key);
                    if(key!=null&&old==null)throw new SecurityException();
                    if("save".equals(action)){
                        Regulation item=new Regulation();
                        item.setSeasonId(season);
                        if(key!=null)item.setRegulationId(key);
                        if(old!=null&&"published".equals(old.getStatus()))throw new IllegalArgumentException("Điều lệ đã công bố: tạo phiên bản mới thay vì sửa trực tiếp.");
                    item.setTitle(req.getParameter("title"));item.setContent(req.getParameter("content"));
                    item.setAttachmentUrl(req.getParameter("attachmentUrl"));item.setStatus(status);item.setUpdatedBy(actor.id());
                    try{item.setVersion(Integer.parseInt(req.getParameter("version")));
                        String date=req.getParameter("effectiveAt");
                        item.setEffectiveAt(date==null||date.isBlank()?null:java.time.LocalDate.parse(date));}
                    catch(java.time.DateTimeException|NumberFormatException e){throw new IllegalArgumentException("Phiên bản hoặc ngày hiệu lực không hợp lệ.");}
                    if("published".equals(status)&&item.getEffectiveAt()==null)item.setEffectiveAt(java.time.LocalDate.now());
                    RegulationService.validate(item);
                        if(key==null)key=dao.insert(c,item);
                        else if(!dao.update(c,item))throw new IllegalArgumentException("Bản ghi không còn có thể chỉnh sửa.");
                    }else if("status".equals(action)&&key!=null){
                        if("published".equals(old.getStatus())&&"draft".equals(status))throw new IllegalArgumentException("Không đưa điều lệ đã công bố về bản nháp. Hãy ẩn hoặc tạo phiên bản mới.");
                        if(!dao.updateStatus(c,season,key,status,actor.id()))throw new IllegalArgumentException("Không cập nhật được trạng thái.");
                    }else throw new IllegalArgumentException("Thao tác không hợp lệ.");
                    AuthDao.audit(c,actor.id(),"CONTENT_REGULATION_"+action.toUpperCase(java.util.Locale.ROOT),"regulations",key,req.getRemoteAddr());
                    c.commit();
                }catch(SQLException|RuntimeException e){c.rollback();throw e;}
            }
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/content/regulations?season="+season+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}
         catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}
         catch(SQLException e){getServletContext().log("Content write SQLState="+e.getSQLState());res.sendError(409,"Không lưu được dữ liệu. Kiểm tra phiên bản trùng hoặc ràng buộc dữ liệu.");}
    }
}
