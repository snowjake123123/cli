package com.huake.erp.model.base.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记「纯文本」字段：XSS 净化时做<b>全量 HTML 转义</b>，而不是"保留安全标签"。
 *
 * <p>背景：{@code XssCleanUtils} 的默认策略是保留 {@code <b>/<img>/<table>} 等排版标签、
 * 只摘除可执行部分（事件属性、{@code javascript:} 协议、{@code <script>} 等），以兼容
 * EDM 邮件模板、公告正文这类富文本字段。但名称、标题、备注、点评等纯文本字段不需要任何 HTML，
 * 净化后仍会残留 {@code <img src="x">} 之类标签，安全测试会判定为"原文入库"。</p>
 *
 * <p>用法：在纯文本字段上标注本注解，净化时整段做 HTML 转义
 * （{@code & < > " '} → 实体），页面按纯文本渲染，不存在可执行片段。</p>
 *
 * @author workbuddy
 * @since 2026-11-09
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface XssPlainText {
}
