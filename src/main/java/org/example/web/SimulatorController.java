package org.example.web;

import jakarta.servlet.http.HttpServletRequest;
import org.example.simulator.SimulationResult;
import org.example.simulator.Strategy;
import org.example.simulator.SimulatorService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulate")
public class SimulatorController {
    private final SimulatorService simulatorService;
    private final RateLimiter rateLimiter;

    public SimulatorController(SimulatorService simulatorService, RateLimiter rateLimiter) {
        this.simulatorService = simulatorService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    public SimulationResult simulate(@RequestBody Strategy strategy, HttpServletRequest request) {
        rateLimiter.check(request.getRemoteAddr());
        return simulatorService.simulate(strategy);
    }
}
