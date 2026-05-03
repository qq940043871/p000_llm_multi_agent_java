package com.multiagent.config.tool;

import com.multiagent.entity.ToolEntity;
import com.multiagent.repository.ToolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ToolInitializer {

    private final ToolRepository toolRepository;

    @Transactional
    public void initBuiltinTools() {
        initVideoTools();
        initImageTools();
        initWechatTools();
        initFileTools();
        initTerminalTools();
        initSearchTools();
        initPreviewTools();
    }

    private void initVideoTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_VIDEO, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("视频工具已存在，跳过初始化");
            return;
        }

        ToolTemplate template = VolcengineVideoTool.getTemplate();
        toolRepository.save(template.toEntity());
        log.info("成功初始化视频工具");
    }

    private void initImageTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_IMAGE, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("图片工具已存在，跳过初始化");
            return;
        }

        ToolTemplate template = VolcengineImageTool.getTemplate();
        toolRepository.save(template.toEntity());
        log.info("成功初始化图片工具");
    }

    private void initWechatTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_WECHAT, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("微信工具已存在，跳过初始化");
            return;
        }

        ToolTemplate template = WechatPublishTool.getTemplate();
        toolRepository.save(template.toEntity());
        log.info("成功初始化微信工具");
    }

    private void initFileTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_FILE, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("文件工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(FileOperationTools.getCreateFileTemplate().toEntity());
        toolRepository.save(FileOperationTools.getReadFileTemplate().toEntity());
        toolRepository.save(FileOperationTools.getListFilesTemplate().toEntity());
        toolRepository.save(FileOperationTools.getEditFileTemplate().toEntity());
        toolRepository.save(FileOperationTools.getDeleteFileTemplate().toEntity());
        log.info("成功初始化文件工具");
    }

    private void initTerminalTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_TERMINAL, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("终端工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(TerminalTools.getExecuteCommandTemplate().toEntity());
        log.info("成功初始化终端工具");
    }

    private void initSearchTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_SEARCH, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("搜索工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(WebSearchTools.getWebSearchTemplate().toEntity());
        log.info("成功初始化搜索工具");
    }

    private void initPreviewTools() {
        if (!toolRepository.findByCategoryAndStatusNot(
                ToolEntity.ToolCategory.BUILTIN_PREVIEW, ToolEntity.Status.DELETED).isEmpty()) {
            log.info("预览工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(PreviewTools.getOpenPreviewTemplate().toEntity());
        log.info("成功初始化预览工具");
    }
}
