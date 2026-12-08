package io.github.pati97084.shortener.click;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.pati97084.shortener.click.UserAgentParser.UserAgentInfo;
import org.junit.jupiter.api.Test;

class UserAgentParserTest {

    @Test
    void desktopChrome() {
        assertThat(UserAgentParser.parse("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"))
                .isEqualTo(new UserAgentInfo(Browser.CHROME, DeviceType.DESKTOP));
    }

    @Test
    void edgeIsNotReportedAsChrome() {
        assertThat(UserAgentParser.parse("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36 Edg/131.0.2903.86").browser())
                .isEqualTo(Browser.EDGE);
    }

    @Test
    void iphoneSafari() {
        assertThat(UserAgentParser.parse("Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) "
                + "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1"))
                .isEqualTo(new UserAgentInfo(Browser.SAFARI, DeviceType.MOBILE));
    }

    @Test
    void androidPhoneAndTablet() {
        assertThat(UserAgentParser.parse("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36").device())
                .isEqualTo(DeviceType.MOBILE);
        assertThat(UserAgentParser.parse("Mozilla/5.0 (Linux; Android 14; SM-X710) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36").device())
                .isEqualTo(DeviceType.TABLET);
    }

    @Test
    void firefoxOnMac() {
        assertThat(UserAgentParser.parse("Mozilla/5.0 (Macintosh; Intel Mac OS X 14.7; rv:133.0) "
                + "Gecko/20100101 Firefox/133.0"))
                .isEqualTo(new UserAgentInfo(Browser.FIREFOX, DeviceType.DESKTOP));
    }

    @Test
    void crawlersAndScriptsAreBots() {
        assertThat(UserAgentParser.parse("Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)")
                .device()).isEqualTo(DeviceType.BOT);
        assertThat(UserAgentParser.parse("curl/8.5.0").device()).isEqualTo(DeviceType.BOT);
        assertThat(UserAgentParser.parse("facebookexternalhit/1.1").device()).isEqualTo(DeviceType.BOT);
        assertThat(UserAgentParser.parse("").device()).isEqualTo(DeviceType.BOT);
        assertThat(UserAgentParser.parse(null).browser()).isEqualTo(Browser.OTHER);
    }
}
