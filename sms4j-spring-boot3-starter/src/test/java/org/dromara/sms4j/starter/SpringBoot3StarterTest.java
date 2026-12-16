package org.dromara.sms4j.starter;

import org.dromara.sms4j.api.SmsBlend;
import org.dromara.sms4j.core.factory.SmsFactory;
import org.dromara.sms4j.provider.config.SmsConfig;
import org.dromara.sms4j.starter.config.SmsMainConfig;
import org.dromara.sms4j.starter.config.SupplierConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Spring Boot 3.x 兼容性集成测试：
 * 验证 sms.blends 嵌套 Map 绑定、实例注册与主配置绑定在 Spring Boot 3 下行为正常。
 */
class SpringBoot3StarterTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class, SmsMainConfig.class, SupplierConfig.class))
            .withPropertyValues(
                    "sms.is-print=false",
                    "sms.restricted=false",
                    "sms.blends.aliyun.supplier=alibaba",
                    "sms.blends.aliyun.access-key-id=test-ak",
                    "sms.blends.aliyun.access-key-secret=test-sk",
                    "sms.blends.aliyun.signature=测试签名",
                    "sms.blends.aliyun.template-id=SMS_001",
                    "sms.blends.aliyun.weight=3");

    @Test
    @SuppressWarnings("unchecked")
    void shouldBindBlendsMapAndRegisterSmsBlend() {
        runner.run(context -> {
            Map<String, Map<String, Object>> blends =
                    (Map<String, Map<String, Object>>) context.getBean("blends");
            assertTrue(blends.containsKey("aliyun"), "sms.blends 下的 aliyun 配置组应绑定成功");
            assertEquals("alibaba", blends.get("aliyun").get("supplier"));

            SmsBlend smsBlend = SmsFactory.getSmsBlend("aliyun");
            assertNotNull(smsBlend, "SmsBlendsInitializer 应按配置创建并注册短信实例");
            assertEquals("alibaba", smsBlend.getSupplier());
        });
    }

    @Test
    void shouldBindSmsMainConfig() {
        runner.run(context -> {
            SmsConfig smsConfig = context.getBean(SmsConfig.class);
            assertFalse(smsConfig.getIsPrint());
            assertFalse(smsConfig.getRestricted());
        });
    }
}
