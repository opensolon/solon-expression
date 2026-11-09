package features.expr;

import org.junit.jupiter.api.Test;
import org.noear.solon.core.Props;
import org.noear.solon.expression.snel.SnEL;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Map 上下文适配：Properties 系按 getProperty 取值（容器语义），普通 Map 保持物理键语义。
 *
 * @author noear 2025/11/9 created
 */
public class MapContextsTest {
    /**
     * 模拟 Solon Props 的宽松 getProperty（kebab / camel 互通）
     */
    static class RelaxedProperties extends Properties {
        @Override
        public String getProperty(String key) {
            String val = super.getProperty(key);
            if (val != null) {
                return val;
            }

            if (key.indexOf('-') >= 0) {
                //kebab -> camel
                StringBuilder buf = new StringBuilder(key.length());
                boolean upper = false;
                for (char c : key.toCharArray()) {
                    if (c == '-') {
                        upper = true;
                    } else {
                        buf.append(upper ? Character.toUpperCase(c) : c);
                        upper = false;
                    }
                }
                return super.getProperty(buf.toString());
            } else {
                //camel -> kebab
                StringBuilder buf = new StringBuilder(key.length() + 4);
                for (char c : key.toCharArray()) {
                    if (Character.isUpperCase(c)) {
                        buf.append('-').append(Character.toLowerCase(c));
                    } else {
                        buf.append(c);
                    }
                }
                return super.getProperty(buf.toString());
            }
        }
    }

    /**
     * issue 场景：配置 key 为 kebab，表达式用 camel（Solon Props 真实场景）
     */
    @Test
    public void case1_props_kebabProp_camelExpr() {
        Props props = new Props();
        props.setProperty("aliyun.oss.access-key-id", "abc");

        assertEquals("abc", SnEL.eval("${aliyun.oss.accessKeyId}", props));
        assertEquals("abc", SnEL.evalTmpl("${aliyun.oss.accessKeyId}", props));
        assertEquals(Boolean.TRUE, SnEL.eval("${aliyun.oss.accessKeyId} == 'abc'", props));

        //#{name} 为变量节点（单段名），同样按容器语义取值
        props.setProperty("access-key-id", "abc");
        assertEquals("abc", SnEL.eval("#{accessKeyId}", props));
        assertEquals("k=abc", SnEL.evalTmpl("k=#{accessKeyId}", props));
    }

    /**
     * Properties 子类（重写了 getProperty）同样按容器语义取值，普通 Map 则不会
     */
    @Test
    public void case2_propertiesSubclass_getProperty() {
        Properties props = new RelaxedProperties();
        props.setProperty("aliyun.oss.access-key-id", "abc");

        assertEquals("abc", SnEL.eval("${aliyun.oss.accessKeyId}", props));
        assertEquals("abc", SnEL.evalTmpl("${aliyun.oss.accessKeyId}", props));

        //同数据的普通 Map：物理键语义（不宽松）
        assertEquals("", SnEL.eval("${aliyun.oss.accessKeyId}", plainMap("aliyun.oss.access-key-id", "abc")));
        assertEquals("abc", SnEL.eval("${aliyun.oss.access-key-id}", plainMap("aliyun.oss.access-key-id", "abc")));
    }

    /**
     * 精确键优先：两种写法并存时各自取自己的值
     */
    @Test
    public void case3_exactKeyWins() {
        Props props = new Props();
        props.setProperty("aliyun.oss.access-key-id", "kebab");
        props.setProperty("aliyun.oss.accessKeyId", "camel");

        assertEquals("camel", SnEL.eval("${aliyun.oss.accessKeyId}", props));
        assertEquals("kebab", SnEL.eval("${aliyun.oss.access-key-id}", props));
    }

    /**
     * 非 String 值：getProperty 取不到时回退 Map#get
     */
    @Test
    public void case4_typedValueFallback() {
        Props props = new Props();
        props.put("count", 32);
        props.put("cache.ttl", 60);

        assertEquals("32", SnEL.evalTmpl("#{count}", props));
        assertEquals("60", SnEL.evalTmpl("${cache.ttl}", props));
    }

    /**
     * 普通 Map 不受影响：仍是物理键语义
     */
    @Test
    public void case5_plainMap_unchanged() {
        Map<String, Object> model = new HashMap<>();
        model.put("aliyun.oss.access-key-id", "abc");

        assertEquals("abc", SnEL.eval("${aliyun.oss.access-key-id}", model));
        //未命中时为空串（模板语义），不是串到 camel 别名上
        assertEquals("", SnEL.eval("${aliyun.oss.accessKeyId}", model));
    }

    /**
     * 裸 Properties（未重写 getProperty）保持精确匹配
     */
    @Test
    public void case6_plainProperties_exact() {
        Properties props = new Properties();
        props.setProperty("aliyun.oss.access-key-id", "abc");

        assertEquals("abc", SnEL.eval("${aliyun.oss.access-key-id}", props));
        assertEquals("", SnEL.eval("${aliyun.oss.accessKeyId}", props));
    }

    private static Map<String, Object> plainMap(String k, Object v) {
        Map<String, Object> map = new HashMap<>();
        map.put(k, v);
        return map;
    }
}
