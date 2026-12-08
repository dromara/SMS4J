package org.dromara.sms4j.chuanglan.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.dromara.sms4j.api.entity.SmsResponse;
import org.dromara.sms4j.api.utils.SmsRespUtils;
import org.dromara.sms4j.chuanglan.config.ChuangLanConfig;
import org.dromara.sms4j.comm.constant.Constant;
import org.dromara.sms4j.comm.constant.SupplierConstant;
import org.dromara.sms4j.comm.delayedTime.DelayedTime;
import org.dromara.sms4j.comm.exception.SmsBlendException;
import org.dromara.sms4j.provider.service.AbstractSmsBlend;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * @author YYM
 * @Date: 2024/2/1 9:04 27
 * @描述: ChuangLanSmsImpl
 **/
@Slf4j
public class ChuangLanSmsImpl extends AbstractSmsBlend<ChuangLanConfig> {

    /**
     * 模板变量键名前缀，创蓝模板变量固定使用 param1、param2 ... 依次对应模板中的 {s}
     */
    private static final String PARAM_KEY_PREFIX = "param";

    /**
     * 创蓝提交成功的响应码
     */
    private static final String SUCCESS_CODE = "0";

    private static final String SUCCESS_CODE_V2 = "000000";

    private final ThreadLocal<Integer> retry = ThreadLocal.withInitial(() -> 0);

    public ChuangLanSmsImpl(ChuangLanConfig config, Executor pool, DelayedTime delayed) {
        super(config, pool, delayed);
    }

    public ChuangLanSmsImpl(ChuangLanConfig config) {
        super(config);
    }

    @Override
    public String getSupplier() {
        return SupplierConstant.CHUANGLAN;
    }

    @Override
    public SmsResponse sendMessage(String phone, String message) {
        return sendMessage(phone, getConfig().getTemplateId(), buildSingleParam(message));
    }

    @Override
    public SmsResponse sendMessage(String phone, LinkedHashMap<String, String> messages) {
        return sendMessage(phone, getConfig().getTemplateId(), messages);
    }

    @Override
    public SmsResponse sendMessage(String phone, String templateId, LinkedHashMap<String, String> messages) {
        return request(Collections.singletonList(phone), templateId, messages);
    }

    @Override
    public SmsResponse massTexting(List<String> phones, String message) {
        return massTexting(phones, getConfig().getTemplateId(), buildSingleParam(message));
    }

    @Override
    public SmsResponse massTexting(List<String> phones, String templateId, LinkedHashMap<String, String> messages) {
        return request(phones, templateId, messages);
    }

    /**
     * 内容发送场景：仅有一个变量时，按 param1 填充模板变量
     *
     * @param message 模板变量值
     * @return 模板变量
     */
    private static LinkedHashMap<String, String> buildSingleParam(String message) {
        LinkedHashMap<String, String> messages = new LinkedHashMap<>(1);
        messages.put(PARAM_KEY_PREFIX + 1, message);
        return messages;
    }

    private SmsResponse request(List<String> phones, String templateId, LinkedHashMap<String, String> messages) {
        List<String> phoneNumbers = phones == null
                ? Collections.<String>emptyList()
                : phones.stream().filter(StrUtil::isNotBlank).collect(Collectors.toList());
        if (phoneNumbers.isEmpty()) {
            return errorResp("手机号不能为空");
        }
        if (StrUtil.isBlank(templateId)) {
            return errorResp("模板 ID 不能为空");
        }
        LinkedHashMap<String, Object> body = buildBody(getConfig(), templateId, phoneNumbers, messages);
        return getSmsResponse(body);
    }

    /**
     * 构建请求体，字段含义见 <a href="https://doc.chuanglan.com/document/HAQYSZKH9HT5Z50L">模板 Id 发送方式接口</a>
     *
     * @param config     创蓝配置
     * @param templateId 模板 ID
     * @param phones     接收手机号
     * @param messages   模板变量
     * @return 请求体
     */
    static LinkedHashMap<String, Object> buildBody(ChuangLanConfig config,
                                                   String templateId,
                                                   List<String> phones,
                                                   LinkedHashMap<String, String> messages) {
        LinkedHashMap<String, Object> body = new LinkedHashMap<>(8);
        body.put("account", config.getAccessKeyId());
        body.put("password", config.getAccessKeySecret());
        body.put("timestamp", String.valueOf(Instant.now().getEpochSecond()));
        // 接口要求 32 位随机字符串，时间戳 1 分钟内有效
        body.put("nonce", IdUtil.fastSimpleUUID());
        body.put("phoneNumbers", String.join(",", phones));
        body.put("templateId", templateId);
        String templateParamJson = buildTemplateParamJson(messages, phones.size());
        if (StrUtil.isNotEmpty(templateParamJson)) {
            body.put("templateParamJson", templateParamJson);
        }
        // 25 年 7 月之前的模板未关联签名，需要显式传递签名
        if (StrUtil.isNotBlank(config.getSignature())) {
            body.put("signature", config.getSignature());
        }
        return body;
    }

    /**
     * 构建模板变量，键名按 param1、param2 ... 顺序对应模板中的 {s}，每个手机号一组变量
     *
     * @param messages   模板变量
     * @param phoneCount 手机号数量
     * @return 模板变量 JSON 数组，无变量时返回 null
     */
    static String buildTemplateParamJson(LinkedHashMap<String, String> messages, int phoneCount) {
        if (messages == null || messages.isEmpty() || phoneCount <= 0) {
            return null;
        }
        JSONObject param = new JSONObject(messages.size());
        int index = 1;
        for (String value : messages.values()) {
            param.set(PARAM_KEY_PREFIX + index++, value);
        }
        JSONArray paramArray = new JSONArray(phoneCount);
        for (int i = 0; i < phoneCount; i++) {
            paramArray.add(param);
        }
        return paramArray.toString();
    }

    private static String buildUrl(String baseUrl, String msgUrl){
        return baseUrl + msgUrl;
    }

    private static LinkedHashMap<String, String> buildHeaders(){
        LinkedHashMap<String, String> headers = new LinkedHashMap<>(1);
        headers.put(Constant.CONTENT_TYPE, Constant.APPLICATION_JSON);
        return headers;
    }

    private SmsResponse getSmsResponse(LinkedHashMap<String, Object> body) {
        ChuangLanConfig config = getConfig();
        SmsResponse smsResponse;
        String reqUrl = buildUrl(config.getBaseUrl(), config.getMsgUrl());
        try {
            smsResponse = getResponse(http.postJson(reqUrl, buildHeaders(), body));
        }catch (SmsBlendException e) {
            smsResponse = errorResp(e.message);
        }
        if (smsResponse.isSuccess() || retry.get() >= getConfig().getMaxRetries()) {
            retry.remove();
            return smsResponse;
        }
        http.safeSleep(getConfig().getRetryInterval());
        retry.set(retry.get() + 1);
        log.warn("短信第 {} 次重新发送", retry.get());
        return getSmsResponse(body);
    }

    private SmsResponse getResponse(JSONObject resJson) {
        String code = resJson.getStr("code");
        return SmsRespUtils.resp(resJson, SUCCESS_CODE.equals(code) || SUCCESS_CODE_V2
                .equals(code), getConfigId());
    }

}
