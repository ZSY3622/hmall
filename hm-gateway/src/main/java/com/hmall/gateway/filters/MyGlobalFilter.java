package com.hmall.gateway.filters;

import com.hmall.common.utils.CollUtils;
import com.hmall.gateway.config.AuthProperties;
import com.hmall.gateway.util.JwtTool;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AuthProperties.class)  //将配置类注册到容器中
public class MyGlobalFilter implements GlobalFilter, Ordered {

    private final JwtTool jwtTool;

    private final AuthProperties authProperties;

    private final AntPathMatcher antPathMatcher = new AntPathMatcher();



    /***
     *
     * @param exchange 请求上下文
     * @param chain 过滤链 ，用于检测通过时放行给下一个过滤器
     * @return
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        //登陆校验
        ServerHttpRequest request = exchange.getRequest();

        // 2.判断是否不需要拦截
        if(isExclude(request.getPath().toString())){
            // 无需拦截，直接放行
            return chain.filter(exchange);
        }

        // 3.获取请求头中的token
        String token = null;
        List<String> authorization = request.getHeaders().get("authorization");
        if (!CollUtils.isEmpty(authorization)) {
            token = authorization.get(0);
        }
        // 4.校验并解析token
        Long userId = null;
        try {
            userId = jwtTool.parseToken(token);
        } catch (Exception e) {
            // 如果无效，拦截
            ServerHttpResponse response = exchange.getResponse();
            response.setRawStatusCode(401); //返回401 页面
            return response.setComplete();
        }
        // 如果有效，传递用户信息,用户信息加入请求头中
        String userInfo = userId.toString();
        ServerWebExchange ex = exchange.mutate() //由于原本的ServerWebExchange为不可变对象，需要复杂一个原来的对象在此基础上修改
                .request(b -> b.header("user-info", userInfo)).build();


        //6. 放行 进入下一个过滤器
        return chain.filter(ex);
    }


    private boolean isExclude(String antPath){
        for (String excludePath : authProperties.getExcludePaths()) {
            // 当前路径是否与 exclude-paths匹配
            if (antPathMatcher.match(excludePath,antPath))
                return true;
        }
        return false;
    }

    /**
     * 过滤器的优先级定义，
     * @return
     */
    @Override
    public int getOrder() {
        // 过滤器执行顺序，值越小，优先级越高
        return 0;
    }
}
