/*
 * Copyright 2017-2025 noear.org and authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.noear.solon.expression.snel;

import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

/**
 * Map 上下文适配
 *
 * <p>
 * {@link Map#get(Object)} 与 {@link Properties#getProperty(String)} 的语义不同：
 * 前者按物理键取值，后者是配置容器的读取口（可被子类重写，如 Solon 的
 * {@code Props} 重写为 kebab/camel 宽松匹配）。
 * 故 {@link Properties} 系模型按 {@code getProperty} 取值，未命中（或非 String 值）再回退
 * {@link Map#get(Object)}；其余 Map 保持 {@link Map#get(Object)} 语义不变。
 * </p>
 *
 * @author noear
 * @since 4.2.0
 */
final class MapContexts {
    private MapContexts() {
    }

    static Function<String, Object> of(Map context) {
        if (context instanceof Properties) {
            Properties props = (Properties) context;

            return name -> {
                //配置容器的读取口（ToProps 可重写为宽松匹配）
                String val = props.getProperty(name);
                if (val != null) {
                    return val;
                }

                //非 String 值（如 put 进去的对象）
                return props.get(name);
            };
        }

        return context::get;
    }
}
