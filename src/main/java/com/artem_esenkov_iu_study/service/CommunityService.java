package com.artem_esenkov_iu_study.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artem_esenkov_iu_study.Telegram.TelegramService;
import com.artem_esenkov_iu_study.model.Bot;
import com.artem_esenkov_iu_study.model.Community;
import com.artem_esenkov_iu_study.repository.BotRepository;
import com.artem_esenkov_iu_study.repository.CommunityRepository;


@Service
public class CommunityService {

    private static final Logger log = LoggerFactory.getLogger(CommunityService.class);
    
    private final CommunityRepository communityRepository;
    private final BotRepository botRepository;
    private final TelegramService telegramService;


    public CommunityService(CommunityRepository communityRepository, BotRepository botRepository, TelegramService telegramService) {
        this.communityRepository = communityRepository;
        this.botRepository = botRepository;
        this.telegramService = telegramService;
    }


    public List<Community> getAllCommunities() {
        return communityRepository.findAll();
    }


    public Community getCommunityById (Long id) {

        Community community = communityRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Community not found"
        ));

        refreshMemberCount(community);

        return community;

    }


    private void refreshMemberCount(Community community) {

        if (community.getChatId() == null || community.getChatId().isBlank() || community.getBots() == null || community.getBots().isEmpty()) {

            return;

        }

        for (Bot bot : community.getBots()) {

            if (!bot.isTokenConfigured() || !"active".equalsIgnoreCase(bot.getStatus())) {

                continue;

            }

            Integer memberCount;

            try {

                memberCount = telegramService.getChatMemberCount(bot, community.getChatId());

            } catch (ResponseStatusException | IllegalStateException | IllegalArgumentException exception) {

                log.warn("Failed to refresh member count for community {} using bot {}", community.getId(), bot.getId());

                continue;

            }

            if (memberCount == null || memberCount < 0) {
                continue;
            }

            String newCount = String.valueOf(memberCount);

            if (!newCount.equals(community.getMemberCount())) {

                community.setMemberCount(newCount);
                communityRepository.save(community);

            }

            return;

        }

    }


    @Transactional
    public Community createCommunity(Community community) {
        
        community.setId(null);
        community.setMemberCount("0");

        return communityRepository.save(community);

    }


    @Transactional
    public void deleteCommunity(Long id) {

        Community community = communityRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Community not found"
        ));

        for (Bot bot : community.getBots()) {bot.setCommunity(null);}

        botRepository.saveAll(community.getBots());
        botRepository.flush();

        communityRepository.delete(community);
    
    }


    public Community updateCommunity(Long id, Community updatedCommunity) {

        Community existingCommunity = communityRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Community not found"
        ));

        existingCommunity.setName(updatedCommunity.getName());
        existingCommunity.setTelegramLink(updatedCommunity.getTelegramLink());
        existingCommunity.setCategory(updatedCommunity.getCategory());
        existingCommunity.setDescription(updatedCommunity.getDescription());
        existingCommunity.setChatId(updatedCommunity.getChatId());

        if (updatedCommunity.getStatus() != null && !updatedCommunity.getStatus().isBlank()) {
            existingCommunity.setStatus(updatedCommunity.getStatus());
        }

        return communityRepository.save(existingCommunity);
    }


    public List<Bot> getCommunityBots(Long communityId) {
        
        Community community = communityRepository.findById(communityId).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Community not found"
        ));

        return community.getBots();

    }


    @Transactional
    public Bot addBotToCommunity(Long communityId, Long botId) {

        Community community = communityRepository.findById(communityId).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Community not found"
        ));

        Bot bot = botRepository.findById(botId).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Bot not found"
        ));

        if (bot.getCommunity() != null) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Bot is already assigned to a community"
            );
        }

        bot.setCommunity(community);

        return botRepository.save(bot);

    }


    @Transactional
    public void removeBotFromCommunity(Long communityId, Long botId) {

        if (!communityRepository.existsById(communityId)) {throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Community not found"
            );
        }

        Bot bot = botRepository.findById(botId).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Bot not found"
        ));

        if (bot.getCommunity() == null || !communityId.equals(bot.getCommunity().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bot is not assigned to this community");
        }

        bot.setCommunity(null);

        botRepository.save(bot);

    }


    public void sendMessageToCommunity(Long communityId, Long botId, String message) {

        Community community = communityRepository.findById(communityId).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Community not found"
        ));

        Bot bot = botRepository.findById(botId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bot not found"));

        if (bot.getCommunity() == null || !communityId.equals(bot.getCommunity().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bot is not assigned to this community");
        }

        if (community.getChatId() == null || community.getChatId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Community chat ID is missing");
        }

        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }

        telegramService.sendMessage(bot, community.getChatId(), message);
    }
}
