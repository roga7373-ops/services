//package com.mda.lesson.api_gateway.interceprotrs;
//
//import org.slf4j.MDC;
//import reactor.core.CoreSubscriber;
//import reactor.core.publisher.Hooks;
//import reactor.core.publisher.Operators;
//
//public class MDCContextLifter {
//
//    public static void enable() {
//        Hooks.resetOnEachOperator("mdc"); // на всякий случай, чтобы не дублировать
//        Hooks.onEachOperator("mdc",
//                Operators.lift((scannable, subscriber) ->
//                        new MDCSubscriber<>(subscriber))
//        );
//    }
//
//    static class MDCSubscriber<T> implements CoreSubscriber<T> {
//
//        private final CoreSubscriber<? super T> actual;
//
//        MDCSubscriber(CoreSubscriber<? super T> actual) {
//            this.actual = actual;
//        }
//
//        @Override
//        public void onSubscribe(org.reactivestreams.Subscription s) {
//            actual.onSubscribe(s);
//        }
//
//        @Override
//        public void onNext(T t) {
//            copyToMDC();
//            actual.onNext(t);
//        }
//
//        @Override
//        public void onError(Throwable t) {
//            copyToMDC();
//            try {
//                actual.onError(t);
//            } finally {
//                MDC.clear();
//            }
//        }
//
//        @Override
//        public void onComplete() {
//            copyToMDC();
//            try {
//                actual.onComplete();
//            } finally {
//                MDC.clear();
//            }
//        }
//
//        @Override
//        public reactor.util.context.Context currentContext() {
//            return actual.currentContext();
//        }
//
//        private void copyToMDC() {
//            var ctx = currentContext();
//
//            if (ctx.hasKey("requestId")) {
//                MDC.put("requestId", ctx.get("requestId"));
//            }
//        }
//    }
//}