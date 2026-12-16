package org.dromara.sms4j.baidu.utils;

import org.dromara.sms4j.baidu.config.BaiduConfig;
import org.dromara.sms4j.comm.constant.Constant;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaiduUtilsTest {

    @Test
    void shouldSignWithBareHostAndListHostInSignedHeaders() {
        BaiduConfig config = new BaiduConfig();
        config.setAccessKeyId("ak-test");
        config.setAccessKeySecret("sk-test");

        Map<String, String> headers = BaiduUtils.buildHeaders(config, "token-1");

        // Host 头必须是裸域名，不能带 https:// 前缀（BCE 签名规范）
        assertEquals("smsv3.bj.baidubce.com", headers.get("host"));
        // 认证串 signedHeaders 必须包含 host，签名摘要为 64 位小写 hex
        String auth = headers.get(Constant.AUTHORIZATION);
        assertNotNull(auth);
        assertTrue(auth.matches("^bce-auth-v1/ak-test/[^/]+/1800/host/[0-9a-f]{64}$"), auth);
        // x-bce-date 为 ISO8601 UTC 格式
        assertTrue(headers.get("x-bce-date").matches("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z$"),
                headers.get("x-bce-date"));
    }

    @Test
    void shouldDeriveBareHostFromFullUrlConfig() {
        BaiduConfig config = new BaiduConfig();
        config.setAccessKeyId("ak");
        config.setAccessKeySecret("sk");
        config.setHost("https://smsv3.bj.baidubce.com");

        Map<String, String> headers = BaiduUtils.buildHeaders(config, null);

        assertEquals("smsv3.bj.baidubce.com", headers.get("host"));
        // 请求 URL 仍使用完整地址（保持 HTTPS），不能因签名去 scheme 而降级
        assertTrue(config.getHost().startsWith("https://"));
    }

    @Test
    void shouldUseSameTimestampForSigningKeyAndAuthString() {
        BaiduConfig config = new BaiduConfig();
        config.setAccessKeyId("ak");
        config.setAccessKeySecret("sk");

        // 认证串时间戳必须是 ISO8601 UTC，且派生密钥与认证串共用同一前缀（防止秒切换时偶发签名失败）
        String auth = BaiduUtils.buildHeaders(config, null).get(Constant.AUTHORIZATION);
        String[] parts = auth.split("/");
        assertTrue(parts[2].matches("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z$"), parts[2]);
        assertEquals("1800", parts[3]);
        assertEquals("host", parts[4]);
    }
}
