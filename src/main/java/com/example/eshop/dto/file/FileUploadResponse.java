package com.example.eshop.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileUploadResponse {

    private String fileName;
    private String fileDownloadUri;
    private String fileType;
    private long size;

    public static FileUploadResponse of(
            String fileName,
            String downloadUri,
            String contentType,
            long size
    ){

        return FileUploadResponse.builder()
                .fileName(fileName)
                .fileDownloadUri(downloadUri)
                .fileType(contentType)
                .size(size)
                .build();

    }

}
