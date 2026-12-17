package com.dp_ua.iksparser.bot.abilities;

import static com.dp_ua.iksparser.bot.abilities.response.ResponseType.MENU;
import static com.dp_ua.iksparser.bot.abilities.response.ResponseType.START;
import static com.dp_ua.iksparser.service.MessageCreator.SERVICE;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.bot.abilities.participant.ParticipantFacade;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class MainFacadeImpl implements MainFacade {

    private final CompetitionFacade competitionFacade;
    private final SubscribeFacade subscribeFacade;
    private final ParticipantFacade participantFacade;
    private final ApplicationEventPublisher publisher;
    private final ResponseContentFactory responseContentFactory;

    @Override
    @Transactional
    public void menu(String chatId, String argument, Integer editMessageId) {
        log.info("Show menu for chatId: {}, argument:{}", chatId, argument);

        var competitionsInfo = competitionFacade.getInfoAboutCompetitions();
        var participantsInfo = participantFacade.getInfoAboutParticipants();
        var subscribeInfo = subscribeFacade.getInfoAboutSubscribes(chatId);

        var generator = responseContentFactory.getContentForResponse(MENU);
        var content = generator.getContainer(competitionsInfo, participantsInfo, subscribeInfo);

        var sendMessageEvent = SERVICE.getSendMessageEvent(chatId, editMessageId, content);
        publisher.publishEvent(sendMessageEvent);
    }

    @Override
    public void start(String chatId) {
        var generator = responseContentFactory.getContentForResponse(START);
        var content = generator.getContainer();

        var sendMessageEvent = SERVICE.getSendMessageEvent(chatId, null, content);
        publisher.publishEvent(sendMessageEvent);
    }

}
