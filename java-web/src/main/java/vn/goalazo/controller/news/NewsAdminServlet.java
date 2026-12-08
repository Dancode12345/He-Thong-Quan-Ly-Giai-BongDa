package vn.goalazo.controller.news;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.news.NewsDao;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.model.news.News;
import vn.goalazo.security.*;
import vn.goalazo.service.SeasonSelection;
import vn.goalazo.service.news.*;

@WebServlet("/manage/content/news")
public final class NewsAdminServlet extends HttpServlet {
    private final NewsDao dao=new NewsDao();

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            Viewer actor=SessionAuth.current(req);
            var seasons=ContentAccess.seasons(actor);
            Long season=SeasonSelection.select(req.getParameter("season"),seasons);
            req.setAttribute("availableSeasons",seasons);
            req.setAttribute("selectedSeason",season);
            req.setAttribute("title","Quản lý tin tức");
            req.setAttribute("pagePath","/manage/content");
            String keyword=req.getParameter("keyword");
            if(keyword!=null&&keyword.length()>255)throw new IllegalArgumentException("Từ khóa quá dài.");
            req.setAttribute("keyword",keyword);
            if(season!=null){
                req.setAttribute("newsList",dao.findBySeason(season,keyword));
                String raw=req.getParameter("editId");
                if(raw!=null&&!raw.isBlank()){
                    try(Connection c=Database.open()){
                        ContentAccess.require(c,actor,season,false);
                        News item=dao.findById(c,season,ContentAccess.id(raw));
                        if(item==null){res.sendError(404);return;}
                        
                        req.setAttribute("editNews",item);
                    }
                }
            }
            req.getRequestDispatcher("/WEB-INF/views/news/manage.jsp").forward(req,res);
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
                    String raw=req.getParameter("newsId");
                    Long key=raw==null||raw.isBlank()?null:ContentAccess.id(raw);
                    News old=key==null?null:dao.findById(c,season,key);
                    if(key!=null&&old==null)throw new SecurityException();
                    if("save".equals(action)){
                        News item=new News();
                        item.setSeasonId(season);
                        if(key!=null)item.setNewsId(key);
                        item.setTitle(req.getParameter("title"));item.setCategory(req.getParameter("category"));
                    item.setContent(req.getParameter("content"));item.setImageUrl(req.getParameter("imageUrl"));item.setStatus(status);
                    item.setAuthorId(old==null?actor.id():old.getAuthorId());
                    if(old!=null)item.setSlug(old.getSlug());
                    NewsService.validate(item);
                        if(key==null)key=dao.insert(c,item);
                        else if(!dao.update(c,item))throw new IllegalArgumentException("Bản ghi không còn có thể chỉnh sửa.");
                    }else if("status".equals(action)&&key!=null){
                        
                        if(!dao.updateStatus(c,season,key,status))throw new IllegalArgumentException("Không cập nhật được trạng thái.");
                    }else throw new IllegalArgumentException("Thao tác không hợp lệ.");
                    AuthDao.audit(c,actor.id(),"CONTENT_NEWS_"+action.toUpperCase(java.util.Locale.ROOT),"news",key,req.getRemoteAddr());
                    c.commit();
                }catch(SQLException|RuntimeException e){c.rollback();throw e;}
            }
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/content/news?season="+season+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}
         catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}
         catch(SQLException e){getServletContext().log("Content write SQLState="+e.getSQLState());res.sendError(409,"Không lưu được dữ liệu. Kiểm tra phiên bản trùng hoặc ràng buộc dữ liệu.");}
    }
}
