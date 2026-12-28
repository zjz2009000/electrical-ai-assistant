package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.IoList;

public interface IoListService {

    IoList generate(DrawingSpec spec);

}