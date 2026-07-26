package org.example.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * When the frontend is bundled into the jar, React Router owns the client-side routes
 * (e.g. /game, /simulator). A direct hit or a browser refresh on one of those lands on the
 * server, so we forward it to index.html and let the SPA boot and route. Requests for the
 * REST API (/api/**), actuator, and real static assets (which contain a ".") are unaffected.
 *
 * Add any new top-level client route to the mapping below.
 */
@Controller
public class SpaForwardingController {

    @GetMapping({"/challenge", "/leaderboard", "/game", "/simulator", "/help"})
    public String forwardSpaRoutes() {
        return "forward:/index.html";
    }
}
