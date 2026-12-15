package com.huake.erp.system.java;

import java.util.Arrays;
import java.util.List;

class Person {
    private String name;

    public Person(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return "Person{name='" + name + "'}";
    }
}

public class JavaPeekTest {
    public static void main(String[] args) {
        List<Person> people = Arrays.asList(
                new Person("Alice"),
                new Person("Bob")
        );

        System.out.println("原始集合: " + people);

        people.stream().peek(p -> p.setName(p.getName().toUpperCase())).toList();


        System.out.println("操作后的集合: " + people);
    }
}
