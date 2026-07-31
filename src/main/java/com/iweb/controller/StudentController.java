package com.iweb.controller;


import cn.hutool.core.util.RandomUtil;
import com.iweb.entity.Student;
import com.iweb.service.IStudentService;
import com.iweb.util.RedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RequestMapping("/student")
@RestController
@RequiredArgsConstructor
public class StudentController {

    @Autowired
    IStudentService studentService;

    @Autowired
    private RedisCache redisCache;

    @Cacheable("student")
    @GetMapping("/findStudentById1/{id}")
    public Student findStudentById1(@PathVariable("id") Integer id){
        Student student = studentService.findStudentById(id);
        return student;
    }

    @GetMapping("/findStudentById2/{id}")
    public Student findStudentById2(@PathVariable("id") Integer id){
        //现根据redis查询
        Student student = redisCache.getCacheObject("student:" + id);
        if(student==null){
            //从数据库查询出
            student = studentService.findStudentById(id);
            //再保存到redis
            redisCache.setCacheObject("student:"+id,student,30, TimeUnit.SECONDS);
        }
        return student;
    }


// 演示雪崩
@GetMapping("/findStudentById3/{id}")
public Student findStudentById3(@PathVariable Integer id){
    String cacheKey = "student:"+id;
    // 先根据id从redis查询
    Student student = redisCache.getCacheObject(cacheKey);
    if(student==null){
        // 从数据库中查询出
        student = studentService.findStudentById(id);
        int timeout = RandomUtil.randomInt(30,120); // 过期时间随机
        // 再保存到redis到
        redisCache.setCacheObject(cacheKey,student,timeout, TimeUnit.SECONDS);
    }
    return student;
   }


    // 演示穿透
    @GetMapping("/findStudentById4/{id}")
    public Student findStudentById4(@PathVariable Integer id){
        String cacheKey = "student:"+id;
        // 先根据id从redis查询
        Student student = redisCache.getCacheObject(cacheKey);
        // "null"
        if("null".equals(student)){
            return null;
        }else if(student==null){
            // 从数据库中查询出
            student = studentService.findStudentById(id);
            int timeout = RandomUtil.randomInt(90,180); // 过期时间随机
            if(student!=null){
                // 再保存到redis到
                redisCache.setCacheObject(cacheKey,student,timeout, TimeUnit.SECONDS);
            }else{
                // 再保存到redis到
                redisCache.setCacheObject(cacheKey,"null",timeout, TimeUnit.SECONDS);
            }
        }
        return student;
    }

    // 演示击穿
    @GetMapping("/findStudentById5/{id}")
    public Student findStudentById5(@PathVariable Integer id){
        String cacheKey = "student:"+id;
        // 先根据id从redis查询
        Student student = redisCache.getCacheObject(cacheKey);
        // "null"
        if(student==null){ // 防止有缓存时造成锁的竞争
            synchronized (cacheKey.intern()){
                // 再次检查缓存，第一个线程执行后将数据保存到redis
                student = redisCache.getCacheObject(cacheKey);
                // "null"
                if("null".equals(student)){
                    return null;
                }else if(student==null){
                    // 从数据库中查询出
                    student = studentService.findStudentById(id);
                    int timeout = RandomUtil.randomInt(90,180); // 过期时间随机
                    if(student!=null){
                        // 再保存到redis到
                        redisCache.setCacheObject(cacheKey,student,timeout, TimeUnit.SECONDS);
                    }else{
                        // 再保存到redis到
                        redisCache.setCacheObject(cacheKey,"null",timeout, TimeUnit.SECONDS);
                    }
                }
            }
        }
        return student;
    }
}

