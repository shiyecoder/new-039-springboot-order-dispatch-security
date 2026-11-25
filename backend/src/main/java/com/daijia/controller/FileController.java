package com.daijia.controller;

import com.daijia.common.BizException;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.SysFile;
import com.daijia.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** 通用文件上传：保存到项目根 uploads/<bizType>/，返回可访问 URL */
@RestController
@RequestMapping("/api/file")
public class FileController {

    @Autowired private SysFileMapper fileMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    private static final Set<String> ALLOW_EXT = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "webp", "gif", "pdf", "doc", "docx", "xls", "xlsx"));

    @PostMapping("/upload")
    @OpLog(module = "文件", action = "上传文件")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(defaultValue = "common") String bizType) throws IOException {
        if (file == null || file.isEmpty()) throw new BizException(400, "请选择要上传的文件");
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOW_EXT.contains(ext)) throw new BizException(400, "不支持的文件类型：" + ext);

        String month = LocalDate.now().toString().substring(0, 7);
        File dir = new File(uploadDir, bizType + "/" + month);
        if (!dir.exists() && !dir.mkdirs()) throw new BizException(500, "上传目录创建失败");

        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        File dest = new File(dir, name);
        file.transferTo(dest.getAbsoluteFile());

        String url = "/uploads/" + bizType + "/" + month + "/" + name;
        SysFile f = new SysFile();
        f.setBizType(bizType);
        f.setOriginName(origin);
        f.setStoragePath(url);
        f.setFileSize(file.getSize());
        f.setMimeType(file.getContentType());
        f.setUploaderId(UserContext.id());
        f.setCreateTime(LocalDateTime.now());
        fileMapper.insert(f);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("fileId", f.getId());
        r.put("url", url);
        r.put("name", origin);
        return Result.ok(r);
    }
}
