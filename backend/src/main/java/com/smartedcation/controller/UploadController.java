package com.smartedcation.controller;

import com.smartedcation.pojo.Result;
import com.smartedcation.utils.AliyunOSSOperator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@RestController
public class UploadController {

    @Autowired
    private AliyunOSSOperator aliyunOSSOperator;

    /**
     * 本地存储目录(OSS不可用时的兜底方案)
     */
    @Value("${se.upload.dir:./upload}")
    private String uploadDir;

    @PostMapping("/upload")
    public Result upload(MultipartFile file) throws Exception {
        log.info("文件上传: {}", file.getOriginalFilename());

        try {
            //优先将文件交给阿里云OSS存储管理
            String url = aliyunOSSOperator.upload(file.getBytes(), file.getOriginalFilename());
            log.info("文件上传OSS, url: {}", url);
            return Result.success(url);
        } catch (Exception e) {
            //OSS密钥缺失 / 无权限 / 网络异常时, 降级保存到本地磁盘, 保证联调可用
            log.warn("OSS上传失败, 降级为本地存储: {}", e.getMessage());
            String url = saveToLocal(file);
            log.info("文件保存到本地磁盘, url: {}", url);
            return Result.success(url);
        }
    }

    /**
     * 保存文件到本地磁盘, 返回可通过 /files/** 访问的相对路径
     */
    private String saveToLocal(MultipartFile file) throws IOException {
        //按年月分目录, 生成不重复的文件名
        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String originalFilename = file.getOriginalFilename();
        String suffix = "";
        if (originalFilename != null && originalFilename.lastIndexOf(".") > -1) {
            suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String fileName = UUID.randomUUID() + suffix;

        Path target = Paths.get(uploadDir, dir, fileName).toAbsolutePath();
        Files.createDirectories(target.getParent());
        file.transferTo(target.toFile());

        return "/files/" + dir + "/" + fileName;
    }
}
