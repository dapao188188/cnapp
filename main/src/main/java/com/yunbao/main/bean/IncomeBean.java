package com.yunbao.main.bean;

import com.alibaba.fastjson.annotation.JSONField;

public class IncomeBean {

    //id
    private int mId;

    //云票/邀请用户数量
    private double mNumber;

    //问题
    private String mAnswer;

    //回答
    private String mQuestion;

    public int getId() {
        return mId;
    }

    @JSONField(name = "id")
    public void setId(int id) {
        mId = id;
    }

    public String getAnswer() {
        return mAnswer;
    }

    @JSONField(name = "answer")
    public void setAnswer(String answer) {
        mAnswer = answer;
    }

    public double getNumber() {
        return mNumber;
    }

    @JSONField(name = "num")
    public void setNumber(double number) {
        mNumber = number;
    }

    public String getQuestion() {
        return mQuestion;
    }

    @JSONField(name = "question")
    public void setQuestion(String question) {
        mQuestion = question;
    }
}
