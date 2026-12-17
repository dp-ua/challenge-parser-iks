package com.dp_ua.iksparser.service.cron;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.controller.BotController;
import com.dp_ua.iksparser.dba.entity.StatisticEntity;
import com.dp_ua.iksparser.dba.service.StatisticService;

@ExtendWith(MockitoExtension.class)
class CronStatisticInformerTest {

    @Mock
    private StatisticService service;
    @Mock
    private BotController bot;
    @InjectMocks
    private CronStatisticInformer informer;

    private static StatisticEntity message(String chatId) {
        return new StatisticEntity(chatId, "name", "text");
    }

    @Test
    void adminGetsYesterdaysMessageCountPerChatFromTheQuietestToTheBusiest() {
        var yesterday = LocalDate.now().minusDays(1);
        when(service.getAllByDate(yesterday)).thenReturn(List.of(
                message("busy"), message("quiet"), message("busy"), message("busy"), message("middle"), message("middle")));

        informer.inform();

        verify(bot).sendMessageToAdmin("quiet: 1\nmiddle: 2\nbusy: 3");
    }

    @Test
    void adminIsNotBotheredWhenNobodyWrote() {
        when(service.getAllByDate(LocalDate.now().minusDays(1))).thenReturn(List.of());

        informer.inform();

        verifyNoInteractions(bot);
    }
}
