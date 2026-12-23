package com.dp_ua.iksparser.bot.command.impl.admin;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.command.AdminAccessCommand;
import com.dp_ua.iksparser.bot.command.CommandInterface;
import com.dp_ua.iksparser.bot.command.CommandProvider;
import com.dp_ua.iksparser.bot.command.impl.CommandMenu;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;

/** The admin sees every admin command with its description and a button for each ready call. */
@ExtendWith(MockitoExtension.class)
class CommandAdminTest {

    @Mock
    private CommandProvider commandProvider;
    @Mock
    private TelegramBotProperties botProperties;
    @Mock
    private ApplicationEventPublisher publisher;
    @Mock
    private ActionController actionController;
    @InjectMocks
    private CommandAdmin command;

    private static AdminAccessCommand admin(String name, String description, List<AdminAccessCommand.AdminButton> buttons) {
        var admin = mock(AdminAccessCommand.class);
        lenient().when(admin.command()).thenReturn(name);
        when(admin.adminDescription()).thenReturn(description);
        lenient().when(admin.adminButtons()).thenReturn(buttons);
        return admin;
    }

    private SendMessage sentMessage() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        return (SendMessage) captor.getValue().getMessage();
    }


    @Test
    @DisplayName("lists described admin commands ordered by name, with a button per ready call; others are left out")
    void listsDescriptionsAndButtons() {
        var update = admin("update", "/update <year> - reload the list", List.of(
                new AdminAccessCommand.AdminButton("Update list 2026", "/update 2026")));
        var send = admin("send", "/send <chatId> <text> - send a message", List.of());
        var hidden = admin("hidden", "", List.of(new AdminAccessCommand.AdminButton("Never", "/hidden")));
        when(botProperties.isAdmin(CHAT)).thenReturn(true);
        var menu = mock(CommandMenu.class);
        when(commandProvider.getCommands()).thenReturn(List.<CommandInterface>of(update, hidden, menu, send));

        command.execute(message(CHAT, "/admin", null));

        var sent = sentMessage();
        assertThat(sent.getText()).isEqualTo(
                "Admin commands:\n\n/send <chatId> <text> - send a message\n\n/update <year> - reload the list");
        var keyboard = (InlineKeyboardMarkup) sent.getReplyMarkup();
        assertThat(keyboard.getKeyboard()).hasSize(1);
        var button = keyboard.getKeyboard().get(0).get(0);
        assertThat(button.getText()).isEqualTo("Update list 2026");
        assertThat(button.getCallbackData()).isEqualTo("/update 2026");
    }

    @Test
    void descriptionOfTheCommandItselfIsAvailableToTheList() {
        assertThat(command.adminDescription()).isEqualTo("/admin - this list");
    }

    @Test
    void notAdminSeesNothing() {
        command.execute(message("/admin"));

        verifyNoInteractions(commandProvider);
    }

    @Test
    @DisplayName("the real admin commands describe themselves and offer buttons only for calls without input")
    void realCommandsDescribeThemselves() {
        var updateDetails = new CommandUpdateDetails();
        var update = new CommandUpdate();
        var duplicates = new CommandDuplicates();
        var send = new CommandSend();

        assertThat(List.of(updateDetails, update, duplicates, send, command))
                .allSatisfy(admin -> assertThat(admin.adminDescription()).startsWith("/" + admin.command()));
        assertThat(List.of(updateDetails, update, duplicates, send, command))
                .allSatisfy(admin -> assertThat(admin.adminDescription()).doesNotContain("*", "_", "[", "`"));
        assertThat(updateDetails.adminButtons()).extracting(AdminAccessCommand.AdminButton::call)
                .containsExactly("/updatedetails closest", "/updatedetails all");
        assertThat(update.adminButtons()).extracting(AdminAccessCommand.AdminButton::call)
                .allSatisfy(call -> assertThat(call).matches("/update [0-9]{4}"));
        assertThat(duplicates.adminButtons()).extracting(AdminAccessCommand.AdminButton::call)
                .containsExactly("/duplicates");
        assertThat(send.adminButtons()).isEmpty();
    }
}
