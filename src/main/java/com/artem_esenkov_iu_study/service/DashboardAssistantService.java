package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.model.DashboardStats;
import org.springframework.stereotype.Service;


@Service
public class DashboardAssistantService {

    public enum Topic {

        TOTAL_SUBSCRIBERS,
        ACTIVE_BOTS,
        ACTIVE_COMMUNITIES,
        SUMMARY,
        UNSUPPORTED

    }


    private final DashboardService dashboardService;


    public DashboardAssistantService(DashboardService dashboardService) {

        this.dashboardService = dashboardService;

    }


        public String answer(Topic topic) {

            return switch (topic) {

                case TOTAL_SUBSCRIBERS -> subscriptions(dashboardService.getStats());

                case ACTIVE_BOTS -> bots(dashboardService.getStats());

                case ACTIVE_COMMUNITIES -> communities(dashboardService.getStats());

                case SUMMARY -> {

                    DashboardStats stats = dashboardService.getStats();

                    yield String.join(" ",
                            bots(stats),
                            communities(stats),
                            subscriptions(stats));

                }

                case UNSUPPORTED ->
                        "I can provide information about total subscriptions, "
                        + "active bots and active communities.";

            };

        }


    private String subscriptions(DashboardStats stats) {

        return "Total subscriptions: %d. A user may belong to multiple communities.".formatted(stats.getTotalSubscribers());

    }


    private String bots(DashboardStats stats) {

        return "Active bots: " + stats.getActiveBots() + ".";

    }


    private String communities(DashboardStats stats) {

        return "Active communities: " + stats.getActiveCommunities() + ".";

    }

}