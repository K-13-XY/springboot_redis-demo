package com.iweb.service.Impl;

import com.iweb.entity.Student;
import com.iweb.mapper.StudentMapper;
import com.iweb.service.IStudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements IStudentService {

    private final StudentMapper studentMapper;

    @Override
    public Student findStudentById(Integer id) {
        return studentMapper.queryStudentById(id);
    }

}
