package com.artem_esenkov_iu_study.controller;

import com.artem_esenkov_iu_study.dto.AssistantRequest;
import com.artem_esenkov_iu_study.dto.AssistantResponse;
import com.artem_esenkov_iu_study.service.AssistantMetricsService;
import com.artem_esenkov_iu_study.service.AssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/assistant")
@CrossOrigin(origins = "http://localhost:5173")
public class AssistantController {

    private final AssistantService assistant;
    private final AssistantMetricsService metrics;


    public AssistantController(

        AssistantService assistant,
        AssistantMetricsService metrics

    ) {

        this.assistant = assistant;
        this.metrics = metrics;

    }


    @PostMapping("/ask")
    public AssistantResponse ask(

        @Valid @RequestBody AssistantRequest request

    ) {

        return assistant.ask(request.question());

    }


    @GetMapping("/metrics")
    public AssistantMetricsService.Snapshot getMetrics() {

        return metrics.snapshot();

    }

}
