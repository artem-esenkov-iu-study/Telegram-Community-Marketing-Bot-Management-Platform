package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.service.DashboardAssistantService.Topic;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


@Service
public class IntentRecognitionService {

    private static final Map<Topic, Set<String>> RULES = Map.of(

            Topic.TOTAL_SUBSCRIBERS, Set.of(

                    "subscribers",
                    "total subscribers",
                    "total subscriptions",
                    "subscriber count",
                    "total subscriber count",
                    "number of subscribers",
                    "total number of subscribers",
                    "how many subscribers",
                    "how many subscribers do i have",
                    "how many subscribers do i have in total",
                    "how many subscribers are there",
                    "how many subscribers are there in total",
                    "how many followers do i have",
                    "total followers",
                    "total audience",
                    "audience size",
                    "what is my total audience",
                    "what is my audience size",
                    "what is my total subscriber count",
                    "show my subscribers",
                    "show total subscribers",
                    "show me my total subscribers",
                    "show me my subscriber count",
                    "how many subscribers across all communities",
                    "how many subscribers do i have across all communities",
                    "how many members do i have in total",
                    "total community members",
                    "total members across all communities",
                    "what is the total number of subscribers",
                    "give me my total subscriber count",
                    "tell me how many subscribers i have"

            ),

            Topic.ACTIVE_BOTS, Set.of(

                    "active bots",
                    "active bot count",
                    "number of active bots",
                    "total active bots",
                    "total number of active bots",
                    "how many active bots",
                    "how many active bots do i have",
                    "how many bots are active",
                    "how many bots are currently active",
                    "how many of my bots are active",
                    "how many active bots are there",
                    "show active bots",
                    "show my active bots",
                    "show me my active bots",
                    "show me the number of active bots",
                    "what is my active bot count",
                    "what is the number of active bots",
                    "give me the number of active bots",
                    "tell me how many bots are active",
                    "current active bot count",
                    "how many bots do i have active",
                    "how many bots have active status"

            ),

            Topic.ACTIVE_COMMUNITIES, Set.of(

                    "active communities",
                    "active community count",
                    "number of active communities",
                    "total active communities",
                    "total number of active communities",
                    "how many active communities",
                    "how many active communities do i have",
                    "how many communities are active",
                    "how many communities are currently active",
                    "how many of my communities are active",
                    "how many active communities are there",
                    "show active communities",
                    "show my active communities",
                    "show me my active communities",
                    "show me the number of active communities",
                    "what is my active community count",
                    "what is the number of active communities",
                    "give me the number of active communities",
                    "tell me how many communities are active",
                    "current active community count",
                    "how many communities do i have active",
                    "how many communities have active status"

            ),

            Topic.SUMMARY, Set.of(

                    "summary",
                    "overview",
                    "statistics",
                    "stats",
                    "dashboard",
                    "dashboard statistics",
                    "dashboard summary",
                    "dashboard overview",
                    "general statistics",
                    "general overview",
                    "quick summary",
                    "quick overview",
                    "show statistics",
                    "show my statistics",
                    "show me my statistics",
                    "show my stats",
                    "show me my stats",
                    "give me a summary",
                    "give me an overview",
                    "give me a quick overview",
                    "give me a short summary",
                    "show dashboard statistics",
                    "show me the dashboard summary",
                    "show me everything",
                    "what are my current statistics",
                    "what are my stats",
                    "what are my current stats",
                    "give me my statistics",
                    "summarize my dashboard",
                    "summarize my statistics",
                    "show me an overview",
                    "give me a general overview",
                    "show me the current statistics",
                    "give me a dashboard summary"

            )

    );


    public Optional<Topic> recognize(String normalizedQuestion) {

        if (normalizedQuestion == null || normalizedQuestion.isBlank()) {

            return Optional.empty();

        }

        for (Map.Entry<Topic, Set<String>> rule : RULES.entrySet()) {

            if (rule.getValue().contains(normalizedQuestion)) {

                return Optional.of(rule.getKey());

            }

        }

        return Optional.empty();

    }

}
