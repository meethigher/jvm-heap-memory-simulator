package top.meethigher.web;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping(value = "/mem", produces = {
        "text/plain;charset=utf-8"
})
public class MemoryController {

    private static final ConcurrentHashMap<String, List<byte[]>> memStorage = new ConcurrentHashMap<>();


    @GetMapping("/gc")
    public String gc() {
        System.gc();
        return "finished";
    }

    /**
     * 模拟突发流量
     */
    @GetMapping(value = "/burst")
    public String burst(
            @RequestParam("objSizeMB") int objSizeMB,
            @RequestParam("objCount") int objCount
    ) {
        String uuid = String.join("-", UUID.randomUUID().toString(), String.valueOf(objCount), String.valueOf(objSizeMB));
        List<byte[]> objects = new ArrayList<>();
        log.info("start -- {} allocate memory", uuid);

        for (int i = 0; i < objCount; i++) {
            byte[] obj = new byte[objSizeMB * 1024 * 1024];
            // 填充数据。模拟真实数据
            Arrays.fill(obj, (byte) (i % 128));
            objects.add(obj);
        }
        memStorage.put(uuid, objects);
        log.info("end -- {} allocate memory", uuid);

        return uuid;
    }

    @GetMapping("/burst1")
    public String burst1(@RequestParam("objSizeMB") int objSizeMB,
                         @RequestParam("objCount") int objCount) {
        List<byte[]> objects = new ArrayList<>();

        for (int i = 0; i < objCount; i++) {
            byte[] obj = new byte[objSizeMB * 1024 * 1024];
            // 填充数据。模拟真实数据
            Arrays.fill(obj, (byte) (i % 128));
            objects.add(obj);
        }

        return "短命对象";
    }

    @GetMapping(value = "/release")
    public String release(
            @RequestParam("uuid") String uuid
    ) {
        memStorage.remove(uuid);
        return uuid;
    }

    @GetMapping(value = "/release/all")
    public String releaseAll() {
        HashSet<String> set = new HashSet<>(memStorage.keySet());
        for (String key : set) {
            memStorage.remove(key);
        }
        return "finished";
    }

    @GetMapping(value = "/list")
    public Set<String> list() {
        return new HashSet<>(memStorage.keySet());
    }


    @GetMapping(value = "/status")
    public String getMemoryStatus() {
        Runtime runtime = Runtime.getRuntime();

        // 获取内存也可以通过 MXBean
//        MemoryMXBean memBean = ManagementFactory.getMemoryMXBean();
//        MemoryUsage heapMemoryUsage = memBean.getHeapMemoryUsage();
//        MemoryUsage nonHeapMemoryUsage = memBean.getNonHeapMemoryUsage();

        long totalMemory = runtime.totalMemory() / 1024 / 1024;
        long freeMemory = runtime.freeMemory() / 1024 / 1024;
        long usedMemory = totalMemory - freeMemory;
        long maxMemory = runtime.maxMemory() / 1024 / 1024;

        StringBuilder status = new StringBuilder();
        status.append("=== JVM内存状态 ===\n");
        status.append("总内存: ").append(totalMemory).append(" MB").append("\n");
        status.append("已用内存: ").append(usedMemory).append(" MB").append("\n");
        status.append("空闲内存: ").append(freeMemory).append(" MB").append("\n");
        status.append("最大内存: ").append(maxMemory).append(" MB").append("\n");
        status.append("堆内存使用率: ").append(String.format("%.2f",
                (double) usedMemory / totalMemory * 100)).append("%\n");
        status.append("堆内存分配率: ").append(String.format("%.2f",
                (double) totalMemory / maxMemory * 100)).append("%\n");
        status.append("存储对象数: ").append(memStorage.size()).append("\n");

        // ===== 追加 GC 信息 =====
        List<java.lang.management.GarbageCollectorMXBean> gcs
                = java.lang.management.ManagementFactory.getGarbageCollectorMXBeans();

        for (java.lang.management.GarbageCollectorMXBean gc : gcs) {
            status.append(gc.getName())
                    .append(": 次数 = ").append(gc.getCollectionCount())
                    .append(", 耗时 = ").append(gc.getCollectionTime()).append(" ms\n");
        }
        return status.toString();
    }
}
