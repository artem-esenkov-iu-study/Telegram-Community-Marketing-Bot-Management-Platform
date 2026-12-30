package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.model.Community;
import com.artem_esenkov_iu_study.model.DashboardStats;
import com.artem_esenkov_iu_study.repository.BotRepository;
import com.artem_esenkov_iu_study.repository.CommunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class DashboardService {

    private final CommunityRepository communityRepository;
    private final BotRepository botRepository;


    public DashboardService(CommunityRepository communityRepository, BotRepository botRepository) {

        this.communityRepository = communityRepository;
        this.botRepository = botRepository;
    
    }


    @Transactional(readOnly = true)
    public DashboardStats getStats() {

        DashboardStats stats = new DashboardStats();

        long activeCommunities = communityRepository.countByStatusIgnoreCase("active");
        long activeBots = botRepository.countByStatusIgnoreCase("active");
        long totalSubscribers = communityRepository.findAll().stream().map(Community::getMemberCount).mapToLong(this::parseMemberCount).sum();

        stats.setActiveCommunities(activeCommunities);
        stats.setActiveBots(activeBots);
        stats.setTotalSubscribers(totalSubscribers);
        stats.setActiveCampaigns(0L);

        return stats;

    }


    private long parseMemberCount(String memberCount) {

        if (memberCount == null || memberCount.isBlank()) {
            return 0L;
        }

        try {

            return Math.max(0L, Long.parseLong(memberCount.trim()));

        } catch (NumberFormatException exception) {

            return 0L;

        }

    }

}
