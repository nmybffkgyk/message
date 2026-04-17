package controller;

import util.MessageUtil;
import java.io.IOException;
import java.util.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import com.google.gson.Gson;

@WebServlet("/MessagesServlet")
public class MessagesServlet extends HttpServlet {
    
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        
        if (session == null || session.getAttribute("user_id") == null) {
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Not authenticated\"}");
            return;
        }
        
        Integer userId = (Integer) session.getAttribute("user_id");
        String action = request.getParameter("action");
        
        System.out.println("=== MessagesServlet GET Started ===");
        System.out.println("Action: " + action);
        System.out.println("User ID: " + userId);
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        if ("getConversations".equals(action)) {
            try {
                List<Map<String, Object>> conversations = MessageUtil.getConversations(userId);
                String jsonResponse = new Gson().toJson(conversations);
                System.out.println("DEBUG: Sending conversations JSON: " + jsonResponse);
                response.getWriter().write(jsonResponse);
            } catch (Exception e) {
                System.err.println("ERROR in getConversations: " + e.getMessage());
                e.printStackTrace();
                response.getWriter().write("{\"error\": \"Error fetching conversations\", \"details\": \"" + e.getMessage() + "\"}");
            }
            
        } else if ("getChatHistory".equals(action)) {
            String otherUserIdStr = request.getParameter("otherUserId");
            
            System.out.println("DEBUG: getChatHistory - otherUserId: " + otherUserIdStr);
            
            if (otherUserIdStr == null || otherUserIdStr.isEmpty()) {
                response.getWriter().write("{\"error\": \"otherUserId parameter required\"}");
                return;
            }
            
            try {
                int otherUserId = Integer.parseInt(otherUserIdStr);
                List<Map<String, Object>> messages = MessageUtil.getMessageHistory(userId, otherUserId);
                String jsonResponse = new Gson().toJson(messages);
                System.out.println("DEBUG: Sending chat history JSON with " + messages.size() + " messages");
                response.getWriter().write(jsonResponse);
            } catch (NumberFormatException e) {
                System.err.println("ERROR: Invalid otherUserId format");
                response.getWriter().write("{\"error\": \"Invalid otherUserId\"}");
            } catch (Exception e) {
                System.err.println("ERROR in getChatHistory: " + e.getMessage());
                e.printStackTrace();
                response.getWriter().write("{\"error\": \"Error fetching messages\", \"details\": \"" + e.getMessage() + "\"}");
            }
        } else {
            response.getWriter().write("{\"error\": \"Unknown action\"}");
        }
        
        System.out.println("=== MessagesServlet GET Ended ===");
    }
    
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        
        if (session == null || session.getAttribute("user_id") == null) {
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Not authenticated\"}");
            return;
        }
        
        Integer userId = (Integer) session.getAttribute("user_id");
        String userEmail = (String) session.getAttribute("email");
        String action = request.getParameter("action");
        
        System.out.println("=== MessagesServlet POST Started ===");
        System.out.println("Action: " + action);
        System.out.println("Current User ID: " + userId);
        System.out.println("Current User Email: " + userEmail);
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        if ("sendMessage".equals(action)) {
            String recipientIdStr = request.getParameter("recipientId");
            String messageText = request.getParameter("messageText");
            
            System.out.println("DEBUG: sendMessage - recipientId: " + recipientIdStr);
            System.out.println("DEBUG: sendMessage - messageText length: " + (messageText != null ? messageText.length() : 0));
            
            if (recipientIdStr == null || messageText == null || messageText.trim().isEmpty()) {
                System.out.println("ERROR: Missing recipientId or messageText");
                response.getWriter().write("{\"error\": \"Missing recipientId or messageText\"}");
                return;
            }
            
            try {
                int recipientId = Integer.parseInt(recipientIdStr);
                
                if (recipientId == userId) {
                    System.out.println("ERROR: User trying to message themselves");
                    response.getWriter().write("{\"error\": \"You cannot message yourself\"}");
                    return;
                }
                
                // Create conversation if it doesn't exist
                MessageUtil.createOrGetConversation(userId, recipientId);
                
                // Save message
                boolean saved = MessageUtil.saveMessage(userId, recipientId, messageText.trim());
                
                if (saved) {
                    // Update conversation timestamp
                    MessageUtil.updateConversationTimestamp(userId, recipientId);
                    response.getWriter().write("{\"status\": \"success\"}");
                    System.out.println("SUCCESS: Message sent and saved");
                } else {
                    System.out.println("ERROR: Failed to save message in database");
                    response.getWriter().write("{\"error\": \"Failed to save message\"}");
                }
                
            } catch (NumberFormatException e) {
                System.err.println("ERROR: Invalid recipientId format");
                response.getWriter().write("{\"error\": \"Invalid recipientId\"}");
            } catch (Exception e) {
                System.err.println("ERROR in sendMessage: " + e.getMessage());
                e.printStackTrace();
                response.getWriter().write("{\"error\": \"" + e.getMessage() + "\"}");
            }
            
        } else if ("startNewChat".equals(action)) {
            String recipientEmail = request.getParameter("recipientEmail");
            
            System.out.println("DEBUG: startNewChat - recipientEmail: " + recipientEmail);
            System.out.println("DEBUG: startNewChat - current user email: " + userEmail);
            
            if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
                System.out.println("ERROR: recipientEmail required");
                response.getWriter().write("{\"error\": \"recipientEmail required\"}");
                return;
            }
            
            try {
                recipientEmail = recipientEmail.trim();
                
                // Check if trying to message themselves
                if (recipientEmail.equalsIgnoreCase(userEmail)) {
                    System.out.println("ERROR: User trying to message themselves");
                    response.getWriter().write("{\"error\": \"You cannot message yourself\"}");
                    return;
                }
                
                Map<String, Object> recipient = MessageUtil.getUserByEmail(recipientEmail);
                
                System.out.println("DEBUG: Recipient lookup result: " + (recipient != null ? "Found" : "Not found"));
                
                if (recipient == null) {
                    System.out.println("ERROR: Email not found or user is not a student");
                    response.getWriter().write("{\"status\": \"error\", \"message\": \"Email not found in system\"}");
                    return;
                }
                
                int recipientId = (Integer) recipient.get("userId");
                String recipientName = (String) recipient.get("fullName");
                
                System.out.println("DEBUG: Recipient found - ID: " + recipientId + ", Name: " + recipientName);
                
                // Create conversation
                boolean created = MessageUtil.createOrGetConversation(userId, recipientId);
                System.out.println("DEBUG: Conversation creation result: " + created);
                
                if (created) {
                    String json = "{\"status\": \"success\", \"recipientId\": " + recipientId + 
                                 ", \"recipientName\": \"" + recipientName + "\"}";
                    response.getWriter().write(json);
                    System.out.println("SUCCESS: Chat started successfully");
                } else {
                    System.out.println("ERROR: Failed to create conversation");
                    response.getWriter().write("{\"error\": \"Failed to create conversation\"}");
                }
            } catch (Exception e) {
                System.err.println("ERROR in startNewChat: " + e.getMessage());
                e.printStackTrace();
                response.getWriter().write("{\"error\": \"" + e.getMessage() + "\"}");
            }
        } else {
            response.getWriter().write("{\"error\": \"Unknown action\"}");
        }
        
        System.out.println("=== MessagesServlet POST Ended ===");
    }
}