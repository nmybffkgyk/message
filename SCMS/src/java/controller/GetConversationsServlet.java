package controller;

import util.MessageUtil;
import java.io.IOException;
import java.util.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import com.google.gson.Gson;

@WebServlet("/GetConversationsServlet")
public class GetConversationsServlet extends HttpServlet {
    
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
        throws ServletException, IOException {
    
    HttpSession session = request.getSession(false);
    
    if (session == null || session.getAttribute("userId") == null) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write("Session expired. Please login again.");
        return;
    }
        
        Integer userId = (Integer) session.getAttribute("user_id");
        
        List<Map<String, Object>> conversations = MessageUtil.getConversations(userId);
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new Gson().toJson(conversations));
    }
}