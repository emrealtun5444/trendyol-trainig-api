package com.trendyol.trainingapi.presentation;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Demo input values; business services receive ordinary order/customer IDs as parameters. */
@Component @Profile("demo") @Getter @Setter
public class DemoFixtureIds {
    private Long orderId;
    private Long customerId;
    private Long productId;
}
