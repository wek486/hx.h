package com.cw.hx;

import com.cw.hx.pojo.Resultful;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;

@Slf4j
@RestControllerAdvice
public class globalException {
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<Resultful> statusError(org.springframework.web.server.ResponseStatusException e) {
        return org.springframework.http.ResponseEntity.status(e.getStatusCode()).body(Resultful.err(e.getReason()));
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public org.springframework.http.ResponseEntity<Resultful> uploadTooLarge() {
        return org.springframework.http.ResponseEntity.status(413).body(Resultful.err("单个文件最多 200 MB，每次请求最多 256 MB"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Resultful inputError(IllegalArgumentException e) {
        return Resultful.err(e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    public Resultful requestError(Exception e) {
        return Resultful.err("请求参数不正确，请检查填写内容");
    }

    @ExceptionHandler(Exception.class)
    public Resultful exception_image(Exception e) {
        log.error("请求处理失败", e);
        return Resultful.err("操作失败，请稍后重试");
    }
}
