package com.riskcontrol.gateway;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 部署清单与代码的一致性：k8s 里挂的 ConfigMap 必须是各模块 application.yml 的副本。
 *
 * <p>副本靠人工同步必然漂移（#2 之前就漏过 show-details），所以把「是否还是副本」钉成测试。
 * 放在 gateway 是因为它的 ConfigMap 最复杂——唯一带路由配置的那个。
 */
class DeployConfigConsistencyTest {

    private static final Path REPO_ROOT = Paths.get("..").toAbsolutePath().normalize();

    private static final Map<String, String> CONFIGMAP_TO_MODULE_CONFIG = Map.of(
            "decision-service-config", "decision-service/src/main/resources/application.yml",
            "operation-service-config", "operation-service/src/main/resources/application.yml",
            "gateway-config", "gateway/src/main/resources/application.yml");

    @Test
    void configMapsMatchModuleConfig() throws Exception {
        Map<String, Map<String, Object>> embedded = embeddedConfigMaps();

        assertThat(embedded.keySet()).isEqualTo(CONFIGMAP_TO_MODULE_CONFIG.keySet());

        CONFIGMAP_TO_MODULE_CONFIG.forEach((configMapName, configPath) -> {
            Map<String, Object> fromCode = loadYaml(REPO_ROOT.resolve(configPath));
            assertThat(embedded.get(configMapName))
                    .as("%s 应与 %s 一致", configMapName, configPath)
                    .isEqualTo(fromCode);
        });
    }

    @Test
    void everyReferencedConfigMapExists() throws Exception {
        Set<String> mounted = new TreeSet<>();
        for (Object doc : loadManifestDocuments()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> manifest = (Map<String, Object>) doc;
            collectConfigMapVolumes(manifest, mounted);
        }

        assertThat(mounted).isNotEmpty();
        assertThat(embeddedConfigMaps().keySet()).containsAll(mounted);
    }

    private static void collectConfigMapVolumes(Object node, Set<String> into) {
        if (node instanceof Map<?, ?> map) {
            map.forEach((key, value) -> {
                if ("configMap".equals(key) && value instanceof Map<?, ?> ref) {
                    Object name = ref.get("name");
                    if (name != null) {
                        into.add(String.valueOf(name));
                    }
                } else {
                    collectConfigMapVolumes(value, into);
                }
            });
        } else if (node instanceof Iterable<?> list) {
            list.forEach(item -> collectConfigMapVolumes(item, into));
        }
    }

    private static Map<String, Map<String, Object>> embeddedConfigMaps() throws Exception {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (Object doc : loadManifestDocuments()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> manifest = (Map<String, Object>) doc;
            if (!"ConfigMap".equals(manifest.get("kind"))) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> metadata = (Map<String, Object>) manifest.get("metadata");
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) manifest.get("data");
            if (metadata == null || data == null || !data.containsKey("application.yml")) {
                continue;
            }
            String applicationYml = String.valueOf(data.get("application.yml"));
            result.put(String.valueOf(metadata.get("name")), new Yaml().load(applicationYml));
        }
        return result;
    }

    private static java.util.List<Object> loadManifestDocuments() throws Exception {
        java.util.List<Object> documents = new java.util.ArrayList<>();
        try (var files = Files.list(REPO_ROOT.resolve("deploy/k8s"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".yaml")).sorted().collect(Collectors.toList())) {
                try (InputStream in = Files.newInputStream(file)) {
                    for (Object doc : new Yaml().loadAll(in)) {
                        if (doc != null) {
                            documents.add(doc);
                        }
                    }
                }
            }
        }
        return documents;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadYaml(Path path) {
        try (InputStream in = Files.newInputStream(path)) {
            return (Map<String, Object>) new Yaml().load(in);
        } catch (Exception e) {
            throw new IllegalStateException("读不了 " + path, e);
        }
    }
}
