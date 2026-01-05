package com.heroku.java.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemPK implements Serializable {

    private static final long serialVersionUID = 1L;

    private Order order;
    private Product product;
}