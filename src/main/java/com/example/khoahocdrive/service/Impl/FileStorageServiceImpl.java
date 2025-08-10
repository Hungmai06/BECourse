package com.example.khoahocdrive.service.Impl;

import com.example.khoahocdrive.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageServiceImpl implements FileStorageService {
    private final Path uploadPath = Paths.get("uploads");

    @Override
    public String storeFile(MultipartFile file) throws Exception {
         try{
             if(!Files.exists(uploadPath)){
                 Files.createDirectories(uploadPath);
             }
             String nameUrl = UUID.randomUUID()+"_"+file.getOriginalFilename();
             Path filePath = uploadPath.resolve(nameUrl);
             Files.copy(file.getInputStream(),filePath, StandardCopyOption.REPLACE_EXISTING);
             return "http://localhost:8081/uploads/" + nameUrl;
         }catch (Exception e){
            throw new Exception(e.getMessage());
         }
    }
}
