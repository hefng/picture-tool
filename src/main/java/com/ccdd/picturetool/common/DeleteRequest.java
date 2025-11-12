package com.ccdd.picturetool.common;

import lombok.Data;

import java.io.Serializable;

@Data
public class DeleteRequest implements Serializable {

    private Long id;

    private static final long serialVersionUID = -3089872653659849785L;
}
