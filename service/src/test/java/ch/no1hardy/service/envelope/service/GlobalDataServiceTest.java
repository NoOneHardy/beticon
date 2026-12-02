package ch.no1hardy.service.envelope.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.envelope.web.GlobalData;
import ch.no1hardy.service.notification.NotificationRes;
import ch.no1hardy.service.notification.NotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static ch.no1hardy.service.notification.NotificationType.NEW_GAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
class GlobalDataServiceTest {
    @Autowired
    private GlobalDataService service;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private NotificationService notificationService;

    @Test
    @DisplayName("createGlobalData() - should show the latest unread notifications of the logged-in user")
    void showsLatestUnreadOfUser() {
        List<NotificationRes> latest = List.of(new NotificationRes("n1", "Title", "Content", "/route", NEW_GAME));
        SecurityHelper.mockUserLogin(authService, "me");
        when(notificationService.getLatestUnread("me")).thenReturn(latest);

        GlobalData globalData = service.createGlobalData();

        assertThat(globalData.notifications()).isEqualTo(latest);
        assertThat(globalData.id()).isNotBlank();
    }

    @Test
    @DisplayName("createGlobalData() - should show no notifications without a login")
    void showsNothingWithoutLogin() {
        SecurityHelper.mockNoLogin(authService);

        assertThat(service.createGlobalData().notifications()).isEmpty();
        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("createGlobalData() - should give every envelope its own id")
    void givesEachEnvelopeItsOwnId() {
        SecurityHelper.mockNoLogin(authService);

        assertThat(service.createGlobalData().id()).isNotEqualTo(service.createGlobalData().id());
    }
}
