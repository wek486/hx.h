package com.cw.hx.controller;

import com.cw.hx.pojo.Resultful;
import com.cw.hx.service.impl.findService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
@Slf4j
@RestController
@RequestMapping("/get_image_list")
public class findcontroller {
   @Autowired
    private findService findS;
   @GetMapping
   public Resultful find(@RequestParam(value="category",required = false)String category,@RequestParam(value = "sort")String sort,@RequestParam(value="page",defaultValue = "0")Integer pages){
//       required = false 表示允许不传；不传时，category 就是 null。
       return Resultful.success(findS.find(category,sort,pages));
   }
}
