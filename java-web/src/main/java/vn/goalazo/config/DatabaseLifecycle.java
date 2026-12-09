package vn.goalazo.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public final class DatabaseLifecycle implements ServletContextListener {
    @Override public void contextDestroyed(ServletContextEvent event) {
        Database.closePool();
    }
}
