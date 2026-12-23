package io.sctrading.touchportal.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Landing page: large touch targets for each tool. */
@WebServlet(name = "tp-hub", urlPatterns = {"/touchportal", "/touchportal/", "/tp", "/tp/"})
public class HubServlet extends TpBaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("pageTitle", "Tools");
        request.setAttribute("ready", !snapshot().isEmpty());
        render(request, response, "tp/hub");
    }
}
