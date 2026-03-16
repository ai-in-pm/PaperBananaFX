package com.ainpm.paperbananafx.speech;

import java.util.List;

public interface SttGateway {
    List<String> transcribeStream();
}
