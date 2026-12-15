package com.huake.erp.workflow.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.json.JSONUtil;
import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnProcess;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.Namespace;
import org.dom4j.QName;

import java.util.Arrays;
import java.util.Objects;

/**
 * BPMN文件生成 工具类
 *
 * @author wangkai
 * @since 2023-02-28
 */
public final class BpmnBuildUtil {

    private static final Namespace NAMESPACE = new Namespace(null, "http://www.omg.org/spec/BPMN/20100524/MODEL");
    private static final Namespace NAMESPACE_BPMNDI = new Namespace("bpmndi", "http://www.omg.org/spec/BPMN/20100524/DI");
    private static final Namespace NAMESPACE_OMGDI = new Namespace("omgdi", "http://www.omg.org/spec/DD/20100524/DI");
    private static final Namespace NAMESPACE_OMGDC = new Namespace("omgdc", "http://www.omg.org/spec/DD/20100524/DC");
    private static final Namespace NAMESPACE_XSI = new Namespace("xsi", "http://www.w3.org/2001/XMLSchema-instance");

    private static final String BPMN_ELEMENT = "bpmnElement";

    private BpmnBuildUtil() {
    }

    /**
     * 构建方法
     *
     * @param process 流程对象
     * @return bpmn/xml格式文本
     */
    public static Document build(BpmnProcess process) {
        Document bpmn = DocumentHelper.createDocument();
        Element root = buildRoot(bpmn);
        buildProcess(root, process);
        Element diagram = root.addElement(
                        new QName("BPMNDiagram", NAMESPACE_BPMNDI))
                .addAttribute("id", "BpmnDiagram_1");
        buildPlane(diagram, process);
        return bpmn;
    }

    /**
     * 构建文件结构
     *
     * @param bpmn 文档对象
     * @return 根节点
     */
    private static Element buildRoot(Document bpmn) {
        Element root = bpmn.addElement(new QName("definitions", NAMESPACE))
                .addNamespace(NAMESPACE_BPMNDI.getPrefix(), NAMESPACE_BPMNDI.getURI())
                .addNamespace(NAMESPACE_OMGDI.getPrefix(), NAMESPACE_OMGDI.getURI())
                .addNamespace(NAMESPACE_OMGDC.getPrefix(), NAMESPACE_OMGDC.getURI())
                .addNamespace(NAMESPACE_XSI.getPrefix(), NAMESPACE_XSI.getURI());
        root.addAttribute("id", "sid-38422fae-e03e-43a3-bef4-bd33b32041b2")
                .addAttribute("targetNamespace", "http://bpmn.io/bpmn")
                .addAttribute("exporter", "bpmn-js (https://demo.bpmn.io)")
                .addAttribute("exporterVersion", "11.4.1");
        return root;
    }

    /**
     * 构建流程信息
     *
     * @param rootEle 根节点dom
     * @param process 流程对象
     */
    private static void buildProcess(Element rootEle, BpmnProcess process) {
        Element processEle = rootEle.addElement("process")
                .addAttribute("id", process.getId())
                .addAttribute("isExecutable", "true");
        buildTasks(processEle, process);
    }

    /**
     * 构建节点信息
     *
     * @param processEle 流程dom
     * @param process    流程对象
     */
    private static void buildTasks(Element processEle, BpmnProcess process) {
        process.getTasks().forEach(task ->
                buildTask(processEle, task)
        );
    }

    private static void buildTask(Element processEle, BpmnTask task) {
        Element taskEle = processEle.addElement(task.getTag());
        taskEle.addAttribute("id", task.getId());
        if (StringUtils.hasValue(task.getName())) {
            taskEle.addAttribute("name", task.getName());
        }
        taskEle.addAttribute("hk_done", task.getDone().toString());
        if (buildSequenceFlow(task, taskEle)) {
            return;
        }
        if (Objects.nonNull(task.getResult())) {
            taskEle.addAttribute("hk_result", task.getResult().toString());
        }
        setHkAttributes(taskEle, task);
        Arrays.stream(task.getIncoming().split(StrPool.COMMA)).forEach(incoming -> {
            if (StringUtils.hasValue(incoming)) {
                taskEle.addElement("incoming").setText(incoming);
            }
        });
        Arrays.stream(task.getOutgoing().split(StrPool.COMMA)).forEach(outgoing -> {
            if (StringUtils.hasValue(outgoing)) {
                taskEle.addElement("outgoing").setText(outgoing);
            }
        });
    }

    private static boolean buildSequenceFlow(BpmnTask task, Element taskEle) {
        if (task.getTag().equalsIgnoreCase("sequenceFlow")) {
            //流节点
            taskEle.addAttribute("sourceRef", task.getSourceRef())
                    .addAttribute("targetRef", task.getTargetRef());
            if (CollUtil.isNotEmpty(task.getConditions())) {
                taskEle.addAttribute("hk_condition", JSONUtil.toJsonStr(task.getConditions()));
            }
            return true;
        }
        return false;
    }

    /**
     * 设置自定义属性
     *
     * @param taskEle dom
     * @param task    节点
     */
    private static void setHkAttributes(Element taskEle, BpmnTask task) {
        if (Objects.isNull(task.getParam())) {
            return;
        }
        setHkAttribute(taskEle, "hk_assignee", task.getParam().getAssignee());
        setHkAttribute(taskEle, "hk_assignee_type", task.getParam().getAssigneeType());
        setHkAttribute(taskEle, "hk_proportion", task.getParam().getProportion());
        setHkAttribute(taskEle, "hk_interceptor", task.getParam().getInterceptor());
        setHkAttribute(taskEle, "hk_front_trigger", task.getParam().getFrontTrigger());
        setHkAttribute(taskEle, "hk_rear_trigger", task.getParam().getRearTrigger());
        setHkAttribute(taskEle, "hk_prompt", task.getParam().getPrompt());
    }

    /**
     * 设置自定义属性
     *
     * @param taskEle  dom
     * @param attrName 属性名
     * @param attrVal  值
     */
    private static void setHkAttribute(Element taskEle, String attrName, Object attrVal) {
        if (Objects.nonNull(attrVal)) {
            taskEle.addAttribute(attrName, String.valueOf(attrVal));
        }
    }

    /**
     * 构建图信息
     *
     * @param diagramEle 图集合dom
     * @param process    流程对象
     */
    private static void buildPlane(Element diagramEle, BpmnProcess process) {
        Element planeElement = diagramEle.addElement(
                        new QName("BPMNPlane", NAMESPACE_BPMNDI))
                .addAttribute("id", process.getPlane().getId())
                .addAttribute(BPMN_ELEMENT, process.getId());
        buildShape(planeElement, process);
        buildEdge(planeElement, process);
    }

    /**
     * 构建节点图信息
     *
     * @param planeElement 图 dom
     * @param process      流程对象
     */
    private static void buildShape(Element planeElement, BpmnProcess process) {
        process.getPlane().getShapes().forEach(shape -> {
            Element shapeElement = planeElement.addElement(
                            new QName("BPMNShape", NAMESPACE_BPMNDI))
                    .addAttribute("id", shape.getId())
                    .addAttribute(BPMN_ELEMENT, shape.getTargetId());
            shapeElement.addElement(new QName("Bounds", NAMESPACE_OMGDC))
                    .addAttribute("x", String.valueOf(shape.getBounds().getX()))
                    .addAttribute("y", String.valueOf(shape.getBounds().getY()))
                    .addAttribute("width", String.valueOf(shape.getBounds().getWidth()))
                    .addAttribute("height", String.valueOf(shape.getBounds().getHeight()));
            Element labelElement = shapeElement.addElement(new QName("BPMNLabel", NAMESPACE_BPMNDI));
            if (shape.getLabel() != null && shape.getLabel().getBounds() != null) {
                labelElement.addElement(new QName("Bounds", NAMESPACE_OMGDC))
                        .addAttribute("x", String.valueOf(shape.getLabel().getBounds().getX()))
                        .addAttribute("y", String.valueOf(shape.getLabel().getBounds().getY()))
                        .addAttribute("width", String.valueOf(shape.getLabel().getBounds().getWidth()))
                        .addAttribute("height", String.valueOf(shape.getLabel().getBounds().getHeight()));
            }
        });
    }

    /**
     * 构建流图信息
     *
     * @param planeElement 图 dom
     * @param process      流程对象
     */
    private static void buildEdge(Element planeElement, BpmnProcess process) {
        process.getPlane().getEdges().forEach(edge -> {
            Element edgeElement = planeElement.addElement(new QName("BPMNEdge", NAMESPACE_BPMNDI))
                    .addAttribute("id", edge.getId())
                    .addAttribute(BPMN_ELEMENT, edge.getTargetId());
            edge.getWayPointer().forEach(wayPoint ->
                    edgeElement.addElement(new QName("waypoint", NAMESPACE_OMGDI))
                            .addAttribute("x", String.valueOf(wayPoint.getX()))
                            .addAttribute("y", String.valueOf(wayPoint.getY()))
            );
        });
    }
}
