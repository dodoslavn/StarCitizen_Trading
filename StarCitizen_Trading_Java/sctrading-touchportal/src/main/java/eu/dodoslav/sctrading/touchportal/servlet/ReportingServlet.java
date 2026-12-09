package eu.dodoslav.sctrading.touchportal.servlet;

import eu.dodoslav.sctrading.core.analysis.ReportingPriority;
import eu.dodoslav.sctrading.touchportal.view.Filters;
import eu.dodoslav.sctrading.webcommon.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Where price data is oldest, so a trip can be planned around reporting it. */
@WebServlet(name = "reporting", urlPatterns = "/reporting")
public class ReportingServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (awaitingData(request, response)) return;

        String system = nameParam(request, "system");
        boolean includeKiosks = flagParam(request, "kiosks");

        Map<String, List<ReportingPriority>> groups =
                ReportingPriority.byPlanet(snapshot(), system, includeKiosks);

        request.setAttribute("pageTitle", "Reporting");
        request.setAttribute("groups", groups);
        request.setAttribute("terminalCount",
                groups.values().stream().mapToInt(List::size).sum());
        request.setAttribute("system", system);
        request.setAttribute("includeKiosks", includeKiosks);
        request.setAttribute("systems", snapshot().systems());
        render(request, response, "reporting");
    }
}
