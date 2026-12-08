package org.dromara.sms4j.chuanglan.config;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.sms4j.comm.constant.Constant;
import org.dromara.sms4j.comm.constant.SupplierConstant;
import org.dromara.sms4j.provider.config.BaseConfig;

/**
 * @author YYM
 * @Date: 2024/1/31 17:56 44
 * @描述: ChuangLanConfig
 **/
@EqualsAndHashCode(callSuper = true)
@Data
public class ChuangLanConfig extends BaseConfig {

    /**
     * 基础路径
     */
    private String baseUrl = Constant.HTTPS_PREFIX + "smssh.253.com/msg";

    /**
     * 短信发送路径
     * 模板 Id 发送方式 /sms/v2/tpl/send，支持单发、群发及模板变量
     * 接口文档：https://doc.chuanglan.com/document/HAQYSZKH9HT5Z50L
     */
    private String msgUrl = "/sms/v2/tpl/send";

    @Override
    public String getSupplier() {
        return SupplierConstant.CHUANGLAN;
    }
}