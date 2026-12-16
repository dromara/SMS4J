package org.dromara.sms4j.chuanglan.service;

import org.dromara.sms4j.chuanglan.config.ChuangLanConfig;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChuangLanSmsImplTest {

    @Test
    void shouldBuildTemplateBodyWithTemplateIdInsteadOfMsg() {
        ChuangLanConfig config = new ChuangLanConfig();
        config.setAccessKeyId("N6000001");
        config.setAccessKeySecret("123456");

        LinkedHashMap<String, String> messages = new LinkedHashMap<>();
        messages.put("code", "123456");

        Map<String, Object> body = ChuangLanSmsImpl
            .buildBody(config, "1021143438", Arrays.asList("17600000000", "15100000000"), messages);

        // 模板 ID 必须放在 templateId，旧实现错误地塞进了 msg
        assertEquals("1021143438", body.get("templateId"));
        assertFalse(body.containsKey("msg"));
        assertEquals("N6000001", body.get("account"));
        assertEquals("123456", body.get("password"));
        assertEquals("17600000000,15100000000", body.get("phoneNumbers"));
        assertTrue(String.valueOf(body.get("nonce")).length() == 32);
        assertTrue(String.valueOf(body.get("timestamp")).matches("\\d{10}"));
    }

    @Test
    void shouldBuildTemplateParamJsonForEachPhone() {
        LinkedHashMap<String, String> messages = new LinkedHashMap<>();
        messages.put("name", "张三");
        messages.put("amount", "13");

        String paramJson = ChuangLanSmsImpl.buildTemplateParamJson(messages, 2);

        assertEquals("[{\"param1\":\"张三\",\"param2\":\"13\"},{\"param1\":\"张三\",\"param2\":\"13\"}]", paramJson);
    }

    @Test
    void shouldOmitTemplateParamJsonWhenNoVariables() {
        ChuangLanConfig config = new ChuangLanConfig();

        Map<String, Object> body = ChuangLanSmsImpl
            .buildBody(config, "1021143438", Arrays.asList("17600000000"), null);

        assertFalse(body.containsKey("templateParamJson"));
        assertNull(ChuangLanSmsImpl.buildTemplateParamJson(null, 1));
    }

    @Test
    void shouldPassSignatureOnlyWhenConfigured() {
        ChuangLanConfig config = new ChuangLanConfig();
        List<String> phones = Arrays.asList("17600000000");

        assertFalse(ChuangLanSmsImpl.buildBody(config, "1021143438", phones, null).containsKey("signature"));

        config.setSignature("【创蓝云智】");
        assertEquals("【创蓝云智】", ChuangLanSmsImpl.buildBody(config, "1021143438", phones, null).get("signature"));
    }

    @Test
    void shouldUseTemplateSendUrlByDefault() {
        ChuangLanConfig config = new ChuangLanConfig();

        assertEquals("https://smssh.253.com/msg/sms/v2/tpl/send", config.getBaseUrl() + config.getMsgUrl());
    }
}
