package com.iweb.service;

import com.iweb.entity.Student;

import java.util.List;

public interface IStudentService {

    // 根据id查询
    Student findStudentById(Integer id);
}
