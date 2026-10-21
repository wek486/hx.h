package com.cw.hx.controller;

import com.cw.hx.pojo.Resultful;
import com.cw.hx.service.impl.searchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
@Slf4j
@RestController
@RequestMapping("/images/search")
public class searchcontroller {
    @Autowired
    private searchService serchS;
    @GetMapping
    public Resultful search(@RequestParam("content") String content,@RequestParam(value="category",required = false)String category,@RequestParam(value = "sort",defaultValue = "relevance")String sort){
        return Resultful.success(serchS.search(content,category,sort));
    }

}
