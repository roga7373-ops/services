//package com.mda.lesson.api_gateway.interceprotrs;
//
//import org.springframework.stereotype.Component;
//import org.springframework.web.server.*;
//import reactor.core.publisher.Mono;
//
//import java.util.UUID;
//
//@Component
//public class MDCWebFilter implements WebFilter {
//
//    public static final String REQUEST_ID = "requestId";
//
//    @Override
//    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
//
//        String requestId = exchange.getRequest()
//                .getHeaders()
//                .getFirst("X-Request-Id");
//
//        if (requestId == null) {
//            requestId = UUID.randomUUID().toString();
//        }
//
//        String finalRequestId = requestId;
//        return chain.filter(exchange)
//                .contextWrite(ctx -> ctx.put(REQUEST_ID, finalRequestId));
//    }
//}
