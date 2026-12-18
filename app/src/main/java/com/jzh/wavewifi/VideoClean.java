package com.jzh.wavewifi;

import android.content.Context;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;

import java.io.File;
import java.nio.ByteBuffer;

/**
 * 本地视频去水印：把带水印的一条边裁掉，或把水印区域打灰，再重新编码导出。
 * 全程离线，只处理用户自己选中的视频文件。
 */
public class VideoClean {

    public interface Cb {
        void on(int pct, String msg);
    }

    /** mode 0 = 裁掉边缘，1 = 打灰遮挡；where 0 下 1 上 2 右 3 左 4 右下 5 左下 6 左上 7 右上 8 底部居中 */
    public static String run(Context c, Uri uri, int mode, int where, int pct, Cb cb) throws Exception {
        int p = Math.max(3, Math.min(60, pct));
        MediaExtractor vEx = new MediaExtractor();
        vEx.setDataSource(c, uri, null);
        int vIdx = -1;
        for (int i = 0; i < vEx.getTrackCount(); i++) {
            MediaFormat mf = vEx.getTrackFormat(i);
            String mime = mf.getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("video/")) {
                vIdx = i;
                break;
            }
        }
        if (vIdx < 0) throw new Exception("这个文件里没有视频轨");

        MediaFormat vf = vEx.getTrackFormat(vIdx);
        vEx.selectTrack(vIdx);
        String vmime = vf.getString(MediaFormat.KEY_MIME);
        int srcW = vf.getInteger(MediaFormat.KEY_WIDTH);
        int srcH = vf.getInteger(MediaFormat.KEY_HEIGHT);
        int rot = vf.containsKey(MediaFormat.KEY_ROTATION) ? vf.getInteger(MediaFormat.KEY_ROTATION) : 0;
        long durUs = vf.containsKey(MediaFormat.KEY_DURATION) ? vf.getLong(MediaFormat.KEY_DURATION) : 0;
        int fps = vf.containsKey(MediaFormat.KEY_FRAME_RATE) ? vf.getInteger(MediaFormat.KEY_FRAME_RATE) : 30;

        boolean swap = rot == 90 || rot == 270 || rot == -90;
        int dispW = swap ? srcH : srcW;
        int dispH = swap ? srcW : srcH;

        int stripW = Math.max(2, dispW * p / 100) & ~1;
        int stripH = Math.max(2, dispH * p / 100) & ~1;

        int keepX = 0, keepY = 0, outW = dispW, outH = dispH;
        int maskX = 0, maskY = 0, maskW = 0, maskH = 0;
        if (mode == 0) {
            switch (where) {
                case 1:
                    keepY = stripH;
                    outH = dispH - stripH;
                    break;
                case 2:
                    outW = dispW - stripW;
                    break;
                case 3:
                    keepX = stripW;
                    outW = dispW - stripW;
                    break;
                default:
                    outH = dispH - stripH;
                    break;
            }
        } else {
            maskW = stripW;
            maskH = stripH;
            switch (where) {
                case 5:
                    maskX = 0;
                    maskY = dispH - maskH;
                    break;
                case 6:
                    maskX = 0;
                    maskY = 0;
                    break;
                case 7:
                    maskX = dispW - maskW;
                    maskY = 0;
                    break;
                case 8:
                    maskX = (dispW - maskW) / 2;
                    maskY = dispH - maskH;
                    break;
                default:
                    maskX = dispW - maskW;
                    maskY = dispH - maskH;
                    break;
            }
        }
        outW &= ~1;
        outH &= ~1;
        if (outW < 16 || outH < 16) throw new Exception("裁得太狠了，留一点画面");

        if (cb != null) cb.on(2, "准备解码…");

        MediaCodec dec = MediaCodec.createDecoderByType(vmime);
        dec.configure(vf, null, null, 0);
        dec.start();

        MediaCodec enc = createEncoder();
        MediaFormat ef = MediaFormat.createVideoFormat("video/avc", outW, outH);
        ef.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        ef.setInteger(MediaFormat.KEY_BIT_RATE, Math.min(8_000_000, Math.max(1_500_000, outW * outH * 3)));
        ef.setInteger(MediaFormat.KEY_FRAME_RATE, Math.max(24, Math.min(60, fps)));
        ef.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        enc.configure(ef, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        enc.start();

        File tmp = new File(c.getCacheDir(), "wave_clean_" + System.currentTimeMillis() + ".mp4");
        MediaMuxer mux = new MediaMuxer(tmp.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        mux.setOrientationHint(0);

        // 音频轨直接搬运，不解码
        MediaExtractor aEx = null;
        int aIdx = -1;
        for (int i = 0; i < vEx.getTrackCount(); i++) {
            MediaFormat mf = vEx.getTrackFormat(i);
            String mime = mf.getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("audio/")) {
                aIdx = i;
                break;
            }
        }
        MediaFormat af = null;
        if (aIdx >= 0) {
            af = vEx.getTrackFormat(aIdx);
            aEx = new MediaExtractor();
            aEx.setDataSource(c, uri, null);
            aEx.selectTrack(aIdx);
            af = aEx.getTrackFormat(aIdx);
        }

        int vTrack = -1, aTrack = -1;
        boolean started = false;
        long basePts = -1;
        int lastPct = -1;

        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean inDone = false, decDone = false, encDone = false, eosSent = false;
        long lastPts = 0;
        long startMs = System.currentTimeMillis();
        long lastOutMs = startMs;

        while (!encDone) {
            if (decDone && !eosSent) eosSent = queueEos(enc);
            if (System.currentTimeMillis() - lastOutMs > 15000 && decDone) {
                throw new Exception("编码器卡住了（这台手机的编码器可能不支持该分辨率），换个视频试试");
            }
            // 1. 送一帧进解码器
            if (!inDone) {
                int ii = dec.dequeueInputBuffer(10000);
                if (ii >= 0) {
                    ByteBuffer ib = dec.getInputBuffer(ii);
                    int sz = ib == null ? -1 : vEx.readSampleData(ib, 0);
                    if (sz < 0) {
                        dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inDone = true;
                    } else {
                        dec.queueInputBuffer(ii, 0, sz, vEx.getSampleTime(), 0);
                        vEx.advance();
                    }
                }
            }

            // 2. 取解码帧
            if (!decDone) {
                int oi = dec.dequeueOutputBuffer(info, 10000);
                if (oi >= 0) {
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        dec.releaseOutputBuffer(oi, false);
                        decDone = true;
                        eosSent = queueEos(enc);
                    } else {
                        Image img = null;
                        try {
                            img = dec.getOutputImage(oi);
                        } catch (Throwable ignored) {
                        }
                        if (img != null && img.getFormat() != android.graphics.ImageFormat.YUV_420_888) {
                            throw new Exception("这个视频的色彩格式特殊（可能是 10bit/HDR），暂不支持");
                        }
                        if (img != null) {
                            long pts = info.presentationTimeUs;
                            if (basePts < 0) basePts = pts;
                            feedEncoder(enc, img, rot, keepX, keepY, mode, maskX, maskY, maskW, maskH, outW, outH, pts);
                            if (cb != null && durUs > 0) {
                                int pc = (int) Math.min(99, Math.max(2, (pts - basePts) * 100 / durUs));
                                if (pc != lastPct) {
                                    lastPct = pc;
                                    cb.on(pc, "正在处理第 " + (int) (pts / 1000000) + " 秒");
                                }
                            }
                        }
                        dec.releaseOutputBuffer(oi, false);
                    }
                }
            }

            // 3. 收编码结果
            while (true) {
                int ei = enc.dequeueOutputBuffer(info, 0);
                if (ei == MediaCodec.INFO_TRY_AGAIN_LATER) break;
                if (ei == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    vTrack = mux.addTrack(enc.getOutputFormat());
                    if (af != null) aTrack = mux.addTrack(af);
                    mux.start();
                    started = true;
                    continue;
                }
                if (ei < 0) continue;
                ByteBuffer ob = enc.getOutputBuffer(ei);
                if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0;
                lastOutMs = System.currentTimeMillis();
                if (info.size > 0 && ob != null && started) {
                    if (aTrack >= 0 && aEx != null) pumpAudio(aEx, mux, aTrack, info.presentationTimeUs);
                    if (info.presentationTimeUs > lastPts) lastPts = info.presentationTimeUs;
                    mux.writeSampleData(vTrack, ob, info);
                }
                boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                enc.releaseOutputBuffer(ei, false);
                if (eos) {
                    encDone = true;
                    break;
                }
            }
        }

        if (aTrack >= 0 && aEx != null) pumpAudio(aEx, mux, aTrack, Long.MAX_VALUE);
        try {
            mux.stop();
        } catch (Throwable ignored) {
        }
        mux.release();

        try {
            dec.stop();
        } catch (Throwable ignored) {
        }
        dec.release();
        try {
            enc.stop();
        } catch (Throwable ignored) {
        }
        enc.release();
        vEx.release();
        if (aEx != null) aEx.release();

        if (tmp.length() < 1024) throw new Exception("编码器没有输出画面，换个视频或换个处理范围试试");
        String saved = U.saveVideo(c, tmp, U.name("wave_clean", ".mp4"));
        //noinspection ResultOfMethodCallIgnored
        tmp.delete();
        if (cb != null) cb.on(100, "完成");
        return (saved == null ? "已生成，但保存到相册失败" : saved)
                + "\n\n尺寸 " + outW + "×" + outH + "，时长约 " + (durUs / 1000000) + " 秒";
    }

    private static MediaCodec createEncoder() throws Exception {
        try {
            android.media.MediaCodecList list = new android.media.MediaCodecList(android.media.MediaCodecList.ALL_CODECS);
            for (android.media.MediaCodecInfo ci : list.getCodecInfos()) {
                if (!ci.isEncoder()) continue;
                for (String t : ci.getSupportedTypes()) {
                    if (!t.equalsIgnoreCase("video/avc")) continue;
                    int[] fmts = ci.getCapabilitiesForType(t).colorFormats;
                    for (int f : fmts) {
                        if (f == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                            return MediaCodec.createByCodecName(ci.getName());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            return MediaCodec.createEncoderByType("video/avc");
        } catch (Throwable t) {
            throw new Exception("这台手机没有可用的 H.264 编码器");
        }
    }

    private static boolean queueEos(MediaCodec enc) {
        try {
            int idx = enc.dequeueInputBuffer(200000);
            if (idx >= 0) {
                enc.queueInputBuffer(idx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void feedEncoder(MediaCodec enc, Image src, int rot, int keepX, int keepY,
                                    int mode, int mx, int my, int mw, int mh,
                                    int outW, int outH, long pts) throws Exception {
        int idx = -1;
        for (int t = 0; t < 200; t++) {
            idx = enc.dequeueInputBuffer(5000);
            if (idx >= 0) break;
        }
        if (idx < 0) return;   // 编码器太慢，丢这一帧保命
        ByteBuffer ib = enc.getInputBuffer(idx);
        int cap = ib == null ? 0 : ib.capacity();
        Image dst = enc.getInputImage(idx);
        if (dst == null) throw new Exception("这台手机的编码器不支持逐帧输入");
        draw(src, dst, rot, keepX, keepY, mode, mx, my, mw, mh, outW, outH);
        enc.queueInputBuffer(idx, 0, cap, pts, 0);
    }

    private static void draw(Image src, Image dst, int rot, int keepX, int keepY,
                             int mode, int mx, int my, int mw, int mh, int outW, int outH) throws Exception {
        Image.Plane[] sp = src.getPlanes();
        Image.Plane[] dp = dst.getPlanes();
        if (sp.length < 3 || dp.length < 3) throw new Exception("色彩格式不支持（需要 YUV420）");
        int W = src.getWidth(), H = src.getHeight();
        for (int p = 0; p < 3; p++) {
            int shift = p == 0 ? 0 : 1;
            int Wp = W >> shift, Hp = H >> shift;
            int DWp = outW >> shift, DHp = outH >> shift;
            if (DWp <= 0 || DHp <= 0) continue;

            ByteBuffer sb = sp[p].getBuffer();
            int sRow = sp[p].getRowStride(), sPix = sp[p].getPixelStride();
            byte[] sArr = new byte[sRow * Hp];
            int cap = sb.capacity();
            for (int y = 0; y < Hp; y++) {
                int off = y * sRow;
                if (off >= cap) break;
                sb.position(off);
                int len = Math.min(sRow, cap - off);
                sb.get(sArr, off, len);
            }

            ByteBuffer db = dp[p].getBuffer();
            int dRow = dp[p].getRowStride(), dPix = dp[p].getPixelStride();
            byte[] dArr = new byte[dRow * DHp];

            int kx = keepX >> shift, ky = keepY >> shift;
            int mxs = mx >> shift, mys = my >> shift, mws = mw >> shift, mhs = mh >> shift;
            blit(sArr, sRow, sPix, Wp, Hp, dArr, dRow, dPix, DWp, DHp,
                    kx, ky, rot, mode == 1, mxs, mys, mws, mhs);

            int dcap = db.capacity();
            for (int y = 0; y < DHp; y++) {
                int off = y * dRow;
                if (off >= dcap) break;
                db.position(off);
                int len = Math.min(dRow, dcap - off);
                db.put(dArr, off, len);
            }
        }
    }


    /** 把源平面按旋转/裁切/遮挡映射到目标平面（纯字节运算，便于单独验证） */
    static void blit(byte[] sArr, int sRow, int sPix, int Wp, int Hp,
                     byte[] dArr, int dRow, int dPix, int DWp, int DHp,
                     int kx, int ky, int rot, boolean mask,
                     int mx, int my, int mw, int mh) {
        for (int dy = 0; dy < DHp; dy++) {
            int ddy = dy + ky;
            int drow = dy * dRow;
            for (int dx = 0; dx < DWp; dx++) {
                int ddx = dx + kx;
                int rx, ry;
                if (rot == 90) {
                    rx = ddy;
                    ry = Hp - 1 - ddx;
                } else if (rot == 180) {
                    rx = Wp - 1 - ddx;
                    ry = Hp - 1 - ddy;
                } else if (rot == 270 || rot == -90) {
                    rx = Wp - 1 - ddy;
                    ry = ddx;
                } else {
                    rx = ddx;
                    ry = ddy;
                }
                if (rx < 0 || rx >= Wp || ry < 0 || ry >= Hp) continue;
                byte v = sArr[ry * sRow + rx * sPix];
                if (mask && ddx >= mx && ddx < mx + mw && ddy >= my && ddy < my + mh) v = (byte) 128;
                dArr[drow + dx * dPix] = v;
            }
        }
    }

    private static void pumpAudio(MediaExtractor aEx, MediaMuxer mux, int track, long uptoPts) {
        try {
            MediaCodec.BufferInfo ai = new MediaCodec.BufferInfo();
            ByteBuffer buf = ByteBuffer.allocate(1024 * 1024);
            while (true) {
                long pts = aEx.getSampleTime();
                if (pts < 0) break;
                if (pts > uptoPts) break;
                buf.clear();
                int sz = aEx.readSampleData(buf, 0);
                if (sz < 0) break;
                ai.offset = 0;
                ai.size = sz;
                ai.presentationTimeUs = pts;
                ai.flags = aEx.getSampleFlags();
                mux.writeSampleData(track, buf, ai);
                aEx.advance();
            }
        } catch (Throwable ignored) {
        }
    }
}