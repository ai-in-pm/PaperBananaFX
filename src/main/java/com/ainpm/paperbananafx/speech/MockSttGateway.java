package com.ainpm.paperbananafx.speech;

import java.util.List;

public class MockSttGateway implements SttGateway {
    @Override
    public List<String> transcribeStream() {
        return List.of("drafting", "method diagram", "with confidence trend");
    }
}
