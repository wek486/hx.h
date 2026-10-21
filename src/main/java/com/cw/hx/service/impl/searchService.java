package com.cw.hx.service.impl;

import com.cw.hx.mapper.searchmapper;
import com.cw.hx.service.interf.search;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class searchService implements search {
     @Autowired
     private searchmapper sm;
    public Object search(String content,String category,String sort) {
       return sm.search(content,category,sort);


    }
}
