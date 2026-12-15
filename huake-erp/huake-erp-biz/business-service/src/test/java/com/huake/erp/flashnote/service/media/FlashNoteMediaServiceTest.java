package com.huake.erp.flashnote.service.media;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 导入视频的文件头检查：播放列表类的文本格式要拒绝（它们会让 ffmpeg 去访问列表里写的地址）；
 * APP 分段录音的合并（本机装了 ffmpeg 才跑）。
 *
 * @since 2026-11-20
 */
class FlashNoteMediaServiceTest {

    @Test
    void failureLogDropsUrlSignatures() {
        String output = "[in#0] Error opening input file https://bucket.oss.example/flash-note/a.webm?OSSAccessKeyId=AK&Signature=S%2B1.";
        String logged = FlashNoteMediaService.withoutSignatures(output);
        assertTrue(logged.contains("https://bucket.oss.example/flash-note/a.webm?…"), logged);
        assertFalse(logged.contains("Signature"), logged);
    }

    @Test
    void playlistsAreRejected() {
        assertTrue(looks("#EXTM3U\n#EXT-X-VERSION:3\nhttp://10.0.0.1/secret"));
        assertTrue(looks("\n  ffconcat version 1.0\nfile '/etc/passwd'"));
        assertTrue(looks("<?xml version=\"1.0\"?><MPD></MPD>"));
        assertTrue(looks("<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\">"));
    }

    @Test
    void extractorReadsOnlyHttpsWithContainerWhitelist(@TempDir Path dir) {
        FlashNoteMediaService media = new FlashNoteMediaService(1);
        ReflectionTestUtils.setField(media, "ffmpegPath", "ffmpeg");
        List<String> args = media.extractCommand("https://oss.test/private.mp4", dir.resolve("audio.mp3").toFile());
        int input = args.indexOf("-i");
        assertEquals("https,tls,tcp", args.get(args.indexOf("-protocol_whitelist") + 1));
        assertTrue(args.indexOf("-protocol_whitelist") < input);
        int whitelist = args.indexOf("-format_whitelist");
        assertTrue(whitelist >= 0 && whitelist < input);
        List<String> formats = List.of(args.get(whitelist + 1).split(","));
        assertTrue(formats.containsAll(List.of("mov", "mp4", "matroska", "webm", "avi", "wav")));
        assertFalse(formats.stream().anyMatch(List.of("hls", "applehttp", "concat", "crypto")::contains));
    }

    @Test
    void realContainersPass() {
        assertFalse(FlashNoteMediaService.looksLikePlaylist(new byte[]{0, 0, 0, 0x20, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'}));
        assertFalse(FlashNoteMediaService.looksLikePlaylist(new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3, 1, 0, 0, 0}));
        assertFalse(FlashNoteMediaService.looksLikePlaylist(new byte[0]));
    }

    @Test
    void segmentsAreJoinedInOrder(@TempDir Path dir) throws Exception {
        FlashNoteMediaService media = mediaWithFfmpeg();
        File first = tone(dir, "a.mp3", 3);
        File second = tone(dir, "b.mp3", 2);
        FlashNoteMediaService.Extracted merged = media.concatAudio(List.of(first, second));
        try {
            assertEquals(5, merged.seconds());
        } finally {
            Files.deleteIfExists(merged.file().toPath());
        }
    }

    @Test
    void stereoMp3DecodingIncludesFullMeeting(@TempDir Path dir) throws Exception {
        FlashNoteMediaService media = mediaWithFfmpeg();
        Path file = dir.resolve("stereo.mp3");
        assertTrue(run("ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-f", "lavfi", "-i", "sine=duration=65",
                "-ar", "48000", "-ac", "2", file.toString()));
        assertEquals(65, media.probeSeconds(file));
        File pcm = media.decodePcm16k(file, 0);
        File head = media.decodePcm16k(file, 10);
        try {
            // 16 kHz、单声道、16 位：每秒 32000 字节（mp3 编解码会在首尾各多出几十毫秒）
            assertEquals(65D, pcm.length() / 32000D, 0.1D);
            assertEquals(10D, head.length() / 32000D, 0.01D, "只解码开头 10 秒");
        } finally {
            Files.deleteIfExists(pcm.toPath());
            Files.deleteIfExists(head.toPath());
        }
    }

    @Test
    void nonMp3SegmentIsRejected(@TempDir Path dir) throws Exception {
        FlashNoteMediaService media = mediaWithFfmpeg();
        File playlist = dir.resolve("evil.mp3").toFile();
        Files.writeString(playlist.toPath(), "#EXTM3U\nfile:///etc/passwd\n");
        FlashNoteMediaException e = assertThrows(FlashNoteMediaException.class, () -> media.concatAudio(List.of(tone(dir, "a.mp3", 1), playlist)));
        assertEquals("录音文件损坏，无法合并", e.getMessage());
    }

    private static FlashNoteMediaService mediaWithFfmpeg() throws Exception {
        Assumptions.assumeTrue(run("ffmpeg", "-version"), "本机没有 ffmpeg");
        FlashNoteMediaService media = new FlashNoteMediaService(2);
        ReflectionTestUtils.setField(media, "ffmpegPath", "ffmpeg");
        ReflectionTestUtils.setField(media, "timeoutMinutes", 5L);
        return media;
    }

    private static File tone(Path dir, String name, int seconds) throws Exception {
        File file = dir.resolve(name).toFile();
        assertTrue(run("ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-f", "lavfi", "-i", "sine=frequency=440:duration=" + seconds,
                "-ac", "1", "-ar", "16000", "-b:a", "96k", file.getAbsolutePath()));
        return file;
    }

    private static boolean run(String... cmd) throws InterruptedException {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return p.waitFor(1, TimeUnit.MINUTES) && p.exitValue() == 0;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean looks(String text) {
        return FlashNoteMediaService.looksLikePlaylist(text.getBytes(StandardCharsets.UTF_8));
    }
}
