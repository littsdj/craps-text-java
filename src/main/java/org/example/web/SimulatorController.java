package org.example.web;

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

    public SimulatorController(SimulatorService simulatorService) {
        this.simulatorService = simulatorService;
    }

    @PostMapping
    public SimulationResult simulate(@RequestBody Strategy strategy) {
        return simulatorService.simulate(strategy);
    }
}
