package eu.dodoslav.sctrading.touchportal.servlet;

import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Landing page: large touch targets for each tool. */
@WebServlet(name = "hub", urlPatterns = "")
public class HubServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("pageTitle", "Tools");
        request.setAttribute("ready", !snapshot().isEmpty());
        render(request, response, "hub");
    }
}
