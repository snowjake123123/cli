package com.huake.erp.business.service.print;

import java.io.File;
import java.util.List;
import java.util.Map;

public class MergePdfParams {
    private List<File> files;
    private List<Map<String, String>> electronicSignaturePathList;
    private List<File> contentFiles;
    private boolean isNeedAttachment;
    private String fileName;
    private boolean hasAttachment;
    private Long billId;
    private Map<String, String> signatureMap;

    // 构造方法
    public MergePdfParams() {
    }

    // Getters and Setters
    public List<File> getFiles() {
        return files;
    }

    public MergePdfParams setFiles(List<File> files) {
        this.files = files;
        return this;
    }

    public List<Map<String, String>> getElectronicSignaturePathList() {
        return electronicSignaturePathList;
    }

    public MergePdfParams setElectronicSignaturePathList(List<Map<String, String>> electronicSignaturePathList) {
        this.electronicSignaturePathList = electronicSignaturePathList;
        return this;
    }

    public List<File> getContentFiles() {
        return contentFiles;
    }

    public MergePdfParams setContentFiles(List<File> contentFiles) {
        this.contentFiles = contentFiles;
        return this;
    }

    public boolean isNeedAttachment() {
        return isNeedAttachment;
    }

    public MergePdfParams setNeedAttachment(boolean needAttachment) {
        isNeedAttachment = needAttachment;
        return this;
    }

    public String getFileName() {
        return fileName;
    }

    public MergePdfParams setFileName(String fileName) {
        this.fileName = fileName;
        return this;
    }

    public boolean isHasAttachment() {
        return hasAttachment;
    }

    public MergePdfParams setHasAttachment(boolean hasAttachment) {
        this.hasAttachment = hasAttachment;
        return this;
    }

    public Long getBillId() {
        return billId;
    }

    public MergePdfParams setBillId(Long billId) {
        this.billId = billId;
        return this;
    }

    public Map<String, String> getSignatureMap() {
        return signatureMap;
    }

    public MergePdfParams setSignatureMap(Map<String, String> signatureMap) {
        this.signatureMap = signatureMap;
        return this;
    }
}
