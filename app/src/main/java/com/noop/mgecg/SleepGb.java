package com.noop.mgecg;

// FILE VERSION 0.120.0 (7 Dec 2026): NEW (SL11c). The gradient-boosting half of sleep stager V3 (SL3 gradient-boosting emissions; SL3 report, SL11b report arm E0p).
//   Per 30-s epoch, the SL3 heart-rate / beat-interval / movement features (SL3 sl3_feat.features + normalise on SL11b's phone-like inputs, written here line by
//   line with numpy's arithmetic: pairwise sums, population SD, linear percentiles), then 1000 small trees (HistGradientBoosting, 250 rounds x 4 stages, fitted on the
//   195 SL4 bench nights; float64 thresholds and leaves from SleepGbData, read once) -> p(wake, light, deep, rem). SleepStagerV3 averages them with its logistic
//   experts in log space and takes the confidence of each epoch from them. Python reference: SL11c phone/v3ref.py (gb_raw, gb_matrix, gb_proba), which equals
//   SL11b's sl3ref.py + v3gb.walk bit for bit. Pure Java (no Android). RESEARCH ONLY: no wrist signal sees brain waves.

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

final class SleepGb {
    private SleepGb() {}

    static final double FS = 4.0;                    // tachogram rate (Hz)
    static final int W5 = 300, W10 = 600;
    static final String[] RAW = {"hr", "hr_sd5", "meannn", "sdnn", "rmssd", "pnn20", "lf", "hf", "lfhf", "hfnu", "vlf", "resp_f", "resp_pk", "dfa_a1", "sampen", "cov5",
            "act", "jerk_max", "posture", "since_move", "until_move", "act_win", "skin_z", "skin_slope"};
    static final String[] ZCOLS = {"hr", "hr_sd5", "meannn", "sdnn", "rmssd", "pnn20", "lf", "hf", "lfhf", "hfnu", "vlf", "resp_f", "resp_pk", "dfa_a1", "sampen", "skin_z"};
    static final String[] CTX = {"hr", "rmssd", "hf", "lfhf", "dfa_a1", "sampen", "resp_pk", "act", "hr_sd5"};
    /** numpy's log1p(k), k = 0..640, as the bench features were computed (x86 numpy 2.5, SIMD log1p): minutes since / until a move and the 21-epoch move
     *  count are whole numbers, the trees split exactly on such values, and the platform's log1p can differ in the last bit (SL11c parity). */
    static final double[] LOG1P_INT = {0.0, 0.6931471805599453, 1.0986122886681098, 1.3862943611198906, 1.6094379124341003, 1.791759469228055, 1.9459101490553132, 2.0794415416798357, 2.1972245773362196, 2.302585092994046, 2.3978952727983707, 2.4849066497880004, 2.5649493574615367, 2.6390573296152584, 2.70805020110221, 2.772588722239781, 2.833213344056216, 2.8903717578961645, 2.9444389791664403, 2.995732273553991, 3.044522437723423, 3.091042453358316, 3.1354942159291497, 3.1780538303479458, 3.2188758248682006, 3.258096538021482, 3.295836866004329, 3.332204510175204, 3.367295829986474, 3.4011973816621555, 3.4339872044851463, 3.4657359027997265, 3.4965075614664802, 3.5263605246161616, 3.5553480614894135, 3.58351893845611, 3.6109179126442243, 3.6375861597263857, 3.6635616461296463, 3.6888794541139363, 3.713572066704308, 3.7376696182833684, 3.7612001156935624, 3.784189633918261, 3.8066624897703196, 3.828641396489095, 3.8501476017100584, 3.871201010907891, 3.8918202981106265, 3.912023005428146, 3.9318256327243257, 3.9512437185814275, 3.970291913552122, 3.9889840465642745, 4.007333185232471, 4.02535169073515, 4.04305126783455, 4.060443010546419, 4.07753744390572, 4.0943445622221, 4.110873864173311, 4.127134385045092, 4.143134726391533, 4.1588830833596715, 4.174387269895637, 4.189654742026425, 4.204692619390966, 4.219507705176107, 4.23410650459726, 4.248495242049359, 4.2626798770413155, 4.276666119016055, 4.290459441148391, 4.30406509320417, 4.31748811353631, 4.330733340286331, 4.343805421853684, 4.356708826689592, 4.3694478524670215, 4.382026634673881, 4.394449154672439, 4.406719247264253, 4.418840607796598, 4.430816798843313, 4.442651256490317, 4.454347296253507, 4.465908118654584, 4.477336814478207, 4.48863636973214, 4.499809670330265, 4.51085950651685, 4.5217885770490405, 4.532599493153256, 4.543294782270004, 4.553876891600541, 4.564348191467836, 4.574710978503383, 4.584967478670572, 4.59511985013459, 4.605170185988092, 4.61512051684126, 4.624972813284271, 4.634728988229636, 4.6443908991413725, 4.653960350157523, 4.663439094112067, 4.672828834461906, 4.68213122712422, 4.6913478822291435, 4.700480365792417, 4.709530201312334, 4.718498871295094, 4.727387818712341, 4.736198448394496, 4.74493212836325, 4.7535901911063645, 4.762173934797756, 4.770684624465665, 4.77912349311153, 4.787491742782046, 4.795790545596741, 4.804021044733257, 4.812184355372417, 4.820281565605037, 4.8283137373023015, 4.836281906951478, 4.844187086458591, 4.852030263919617, 4.859812404361672, 4.867534450455582, 4.875197323201151, 4.882801922586371, 4.890349128221754, 4.897839799950911, 4.90527477843843, 4.912654885736052, 4.919980925828125, 4.927253685157205, 4.9344739331306915, 4.941642422609304, 4.948759890378168, 4.955827057601261, 4.962844630259907, 4.969813299576001, 4.976733742420574, 4.983606621708336, 4.990432586778736, 4.997212273764115, 5.003946305945459, 5.0106352940962555, 5.017279836814924, 5.0238805208462765, 5.030437921392435, 5.0369526024136295, 5.043425116919247, 5.049856007249537, 5.056245805348308, 5.062595033026967, 5.0689042022202315, 5.075173815233827, 5.081404364984463, 5.087596335232384, 5.093750200806762, 5.099866427824199, 5.10594547390058, 5.111987788356544, 5.117993812416755, 5.123963979403259, 5.1298987149230735, 5.135798437050262, 5.14166355650266, 5.147494476813453, 5.153291594497779, 5.159055299214529, 5.1647859739235145, 5.170483995038151, 5.176149732573829, 5.181783550292085, 5.187385805840755, 5.19295685089021, 5.198497031265826, 5.204006687076795, 5.209486152841421, 5.214935757608986, 5.220355825078324, 5.225746673713202, 5.231108616854587, 5.236441962829949, 5.241747015059643, 5.247024072160486, 5.25227342804663, 5.2574953720277815, 5.262690188904886, 5.267858159063328, 5.272999558563747, 5.278114659230517, 5.2832037287379885, 5.288267030694535, 5.293304824724492, 5.298317366548036, 5.303304908059076, 5.308267697401205, 5.313205979041787, 5.318119993844216, 5.3230099791384085, 5.327876168789581, 5.332718793265369, 5.337538079701318, 5.342334251964811, 5.3471075307174685, 5.351858133476067, 5.356586274672012, 5.3612921657094255, 5.365976015021851, 5.3706380281276624, 5.375278407684165, 5.37989735354046, 5.384495062789089, 5.389071729816501, 5.393627546352362, 5.3981627015177525, 5.402677381872279, 5.407171771460119, 5.4116460518550396, 5.41610040220442, 5.420534999272286, 5.424950017481403, 5.429345628954441, 5.43372200355424, 5.438079308923196, 5.442417710521793, 5.44673737166631, 5.4510384535657, 5.455321115357702, 5.459585514144159, 5.4638318050256105, 5.4680601411351315, 5.472270673671475, 5.476463551931511, 5.480638923341991, 5.484796933490655, 5.488937726156687, 5.493061443340548, 5.497168225293202, 5.501258210544727, 5.5053315359323625, 5.5093883366279774, 5.5134287461649825, 5.517452896464707, 5.521460917862246, 5.5254529391317835, 5.529429087511423, 5.53338948872752, 5.537334267018537, 5.541263545158426, 5.545177444479562, 5.54907608489522, 5.552959584921617, 5.556828061699537, 5.560681631015528, 5.564520407322694, 5.568344503761097, 5.572154032177765, 5.575949103146316, 5.579729825986222, 5.583496308781699, 5.58724865840025, 5.5909869805108565, 5.594711379601839, 5.598421958998375, 5.602118820879701, 5.605802066295998, 5.60947179518496, 5.6131281063880705, 5.616771097666572, 5.62040086571715, 5.6240175061873385, 5.627621113690637, 5.631211781821365, 5.634789603169249, 5.638354669333745, 5.641907070938114, 5.645446897643238, 5.648974238161206, 5.652489180268651, 5.655991810819852, 5.659482215759621, 5.662960480135946, 5.666426688112432, 5.66988092298052, 5.673323267171493, 5.676753802268282, 5.680172609017068, 5.683579767338681, 5.68697535633982, 5.69035945432406, 5.6937321388027, 5.697093486505405, 5.700443573390687, 5.703782474656201, 5.707110264748875, 5.71042701737487, 5.713732805509369, 5.717027701406222, 5.720311776607412, 5.723585101952381, 5.726847747587197, 5.730099782973574, 5.733341276897746, 5.736572297479192, 5.739792912179234, 5.7430031878094825, 5.746203190540153, 5.749392985908253, 5.752572638825633, 5.755742213586912, 5.75890177387728, 5.762051382780177, 5.765191102784844, 5.768320995793772, 5.771441123130016, 5.7745515455444085, 5.777652323222656, 5.780743515792329, 5.783825182329737, 5.786897381366708, 5.7899601708972535, 5.793013608384144, 5.796057750765372, 5.799092654460526, 5.802118375377063, 5.805134968916488, 5.808142489980444, 5.811140992976701, 5.814130531825066, 5.817111159963204, 5.820082930352362, 5.823045895483019, 5.82600010738045, 5.8289456176102075, 5.831882477283517, 5.834810737062605, 5.8377304471659395, 5.840641657373398, 5.84354441703136, 5.846438775057725, 5.849324779946859, 5.8522024797744745, 5.855071922202427, 5.857933154483459, 5.860786223465865, 5.863631175598097, 5.8664680569332965, 5.869296913133774, 5.872117789475416, 5.87493073085203, 5.877735781779639, 5.8805329864007, 5.883322388488279, 5.886104031450156, 5.8888779583328805, 5.8916442118257715, 5.8944028342648505, 5.8971538676367405, 5.8998973535824915, 5.902633333401366, 5.905361848054571, 5.908082938168931, 5.910796644040527, 5.91350300563827, 5.916202062607435, 5.918893854273146, 5.921578419643816, 5.924255797414532, 5.926926025970411, 5.929589143389895, 5.932245187448011, 5.934894195619588, 5.937536205082426, 5.940171252720432, 5.942799375126701, 5.945420608606575, 5.948034989180646, 5.950642552587727, 5.953243334287785, 5.955837369464831, 5.958424693029782, 5.961005339623274, 5.963579343618446, 5.966146739123692, 5.968707559985366, 5.971261839790462, 5.973809611869261, 5.976350909297934, 5.978885764901122, 5.981414211254481, 5.983936280687191, 5.986452005284438, 5.988961416889864, 5.991464547107982, 5.993961427306569, 5.996452088619021, 5.998936561946683, 6.0014148779611505, 6.003887067106539, 6.0063531596017325, 6.008813185442595, 6.0112671744041615, 6.013715156042802, 6.016157159698354, 6.018593214496234, 6.021023349349527, 6.023447592961033, 6.025865973825314, 6.028278520230698, 6.030685260261263, 6.0330862217988015, 6.035481432524756, 6.037870919922137, 6.040254711277414, 6.042632833682381, 6.045005314036012, 6.0473721790462776, 6.049733455231958, 6.052089168924417, 6.054439346269371, 6.056784013228625, 6.059123195581797, 6.061456918928017, 6.063785208687608, 6.066108090103747, 6.068425588244111, 6.07073772800249, 6.073044534100405, 6.075346031088684, 6.077642243349034, 6.07993319509559, 6.082218910376446, 6.0844994130751715, 6.0867747269123065, 6.089044875446846, 6.091309882077698, 6.093569770045136, 6.095824562432225, 6.09807428216624, 6.100318952020064, 6.102558594613569, 6.104793232414985, 6.1070228877422545, 6.1092475827643655, 6.111467339502679, 6.113682179832232, 6.115892125483034, 6.118097198041348, 6.12029741895095, 6.1224928095143865, 6.124683390894205, 6.126869184114185, 6.129050210060545, 6.131226489483141, 6.133398042996649, 6.135564891081739, 6.137727054086234, 6.139884552226255, 6.142037405587356, 6.144185634125646, 6.1463292576688975, 6.148468295917647, 6.150602768446279, 6.152732694704104, 6.154858094016418, 6.156978985585555, 6.159095388491933, 6.161207321695077, 6.163314804034641, 6.16541785423142, 6.1675164908883415, 6.169610732491456, 6.171700597410915, 6.173786103901937, 6.175867270105761, 6.1779441140506, 6.180016653652572, 6.182084906716632, 6.184148890937483, 6.186208623900494, 6.18826412308259, 6.1903154058531475, 6.192362489474872, 6.194405391104672, 6.19644412779452, 6.198478716492308, 6.20050917404269, 6.202535517187923, 6.20455776256869, 6.206575926724928, 6.208590026096629, 6.210600077024653, 6.212606095751519, 6.214608098422191, 6.2166061010848646, 6.218600119691729, 6.220590170099739, 6.222576268071369, 6.22455842927536, 6.226536669287466, 6.2285110035911835, 6.230481447578482, 6.2324480165505225, 6.234410725718371, 6.236369590203704, 6.238324625039508, 6.240275845170769, 6.2422232654551655, 6.244166900663736, 6.246106765481563, 6.248042874508429, 6.249975242259483, 6.251903883165888, 6.253828811575473, 6.255750041753367, 6.257667587882639, 6.259581464064923, 6.261491684321042, 6.263398262591624, 6.26530121273771, 6.267200548541362, 6.269096283706261, 6.270988431858299, 6.272877006546167, 6.274762021241939, 6.2766434893416445, 6.278521424165844, 6.280395838960195, 6.282266746896006, 6.284134161070802, 6.285998094508865, 6.2878585601617845, 6.289715570908998, 6.29156913955832, 6.293419278846481, 6.295266001439646, 6.297109319933935, 6.298949246855942, 6.300785794663244, 6.302618975744905, 6.304448802421981, 6.306275286948016, 6.3080984415095305, 6.309918278226516, 6.311734809152915, 6.313548046277095, 6.315358001522335, 6.317164686747284, 6.318968113746434, 6.320768294250582, 6.322565239927284, 6.324358962381311, 6.326149473155099, 6.327936783729195, 6.329720905522696, 6.331501849893691, 6.333279628139691, 6.335054251498059, 6.336825731146441, 6.338594078203183, 6.340359303727752, 6.342121418721152, 6.343880434126331, 6.345636360828596, 6.3473892096560105, 6.349138991379798, 6.35088571671474, 6.352629396319567, 6.354370040797351, 6.3561076606958915, 6.3578422665081, 6.359573868672378, 6.361302477572996, 6.363028103540465, 6.364750756851911, 6.366470447731438, 6.368187186350492, 6.369900982828227, 6.371611847231857, 6.373319789577012, 6.375024819828097, 6.376726947898627, 6.3784261836515865, 6.380122536899765, 6.3818160174060985, 6.3835066348840055, 6.385194398997726, 6.386879319362645, 6.38856140554563, 6.39024066706535, 6.391917113392602, 6.393590753950631, 6.395261598115449, 6.396929655216146, 6.398594934535208, 6.400257445308821, 6.401917196727186, 6.403574197934815, 6.405228458030842, 6.406879986069314, 6.408528791059498, 6.410174881966167, 6.411818267709897, 6.413458957167357, 6.415096959171596, 6.416732282512326, 6.418364935936212, 6.419994928147142, 6.421622267806518, 6.423246963533519, 6.424869023905388, 6.42648845745769, 6.428105272684596, 6.429719478039138, 6.431331081933479, 6.432940092739179, 6.434546518787453, 6.436150368369428, 6.437751649736401, 6.439350371100098, 6.440946540632921, 6.4425401664681985, 6.444131256700441, 6.4457198193855785, 6.447305862541213, 6.448889394146858, 6.450470422144176, 6.452048954437226, 6.453624998892692, 6.455198563340122, 6.456769655572163, 6.45833828334479, 6.459904454377535, 6.461468176353717, 6.46302945692067};

    /** log1p of a whole number 0..640 from LOG1P_INT, else Math.log1p. */
    static double log1pInt(double x) { return x >= 0 && x <= 640 && x == Math.rint(x) ? LOG1P_INT[(int) x] : Math.log1p(x); }

    // ------------------------------------------------------------------ model (trees)
    static final class Tree { byte[] feat; byte[] left, right; boolean[] missLeft; double[] thr, val; }
    static final class Model { String[] names; double[] base; int nIter; Tree[][] trees; int[] col; }

    private static Model MODEL; private static boolean tried;

    /** The trees (null when SleepGbData cannot be read; V3 then falls back to its logistic experts alone). */
    static synchronized Model model() {
        if (!tried) {
            tried = true;
            try { MODEL = parse(SleepGbData.bytes()); } catch (Throwable t) { MODEL = null; }
        }
        return MODEL;
    }

    static Model parse(byte[] bytes) {
        ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (b.get() != 'V' || b.get() != '3' || b.get() != 'G' || b.get() != 'C') throw new IllegalArgumentException("not a V3GC model");
        int ver = b.getInt(), nF = b.getInt();
        if (ver != 1) throw new IllegalArgumentException("V3GC version " + ver);
        Model m = new Model(); m.names = new String[nF];
        for (int i = 0; i < nF; i++) { int L = b.getShort(); byte[] s = new byte[L]; b.get(s); m.names[i] = new String(s, java.nio.charset.Charset.forName("UTF-8")); }
        m.base = new double[4]; for (int c = 0; c < 4; c++) m.base[c] = b.getDouble();
        m.nIter = b.getInt(); m.trees = new Tree[m.nIter][4];
        for (int i = 0; i < m.nIter; i++) for (int c = 0; c < 4; c++) {
            int nn = b.getShort(); Tree t = new Tree();
            t.feat = new byte[nn]; t.left = new byte[nn]; t.right = new byte[nn]; t.thr = new double[nn]; t.val = new double[nn]; t.missLeft = new boolean[nn];
            for (int k = 0; k < nn; k++) {
                byte f = b.get(); t.feat[k] = f;
                if (f < 0) { t.val[k] = b.getDouble(); continue; }
                if (f >= nF) throw new IllegalArgumentException("V3GC feature " + f);
                t.thr[k] = b.getDouble(); t.missLeft[k] = b.get() != 0; t.left[k] = b.get(); t.right[k] = b.get();
                if (t.left[k] < 0 || t.left[k] >= nn || t.right[k] < 0 || t.right[k] >= nn) throw new IllegalArgumentException("V3GC node");
            }
            m.trees[i][c] = t;
        }
        if (b.remaining() != 0) throw new IllegalArgumentException("V3GC trailing bytes");
        String[] nm = names();
        m.col = new int[nF];
        for (int j = 0; j < nF; j++) { m.col[j] = -1; for (int i = 0; i < nm.length; i++) if (nm[i].equals(m.names[j])) m.col[j] = i; }
        return m;
    }

    /** Class probabilities in the trees' order (SL3: deep, rem, light, wake) for one row of the model's features (NaN = missing). = sklearn predict_proba. */
    static double[] proba(Model m, double[] x) {
        double[] raw = m.base.clone();
        for (int i = 0; i < m.nIter; i++) for (int c = 0; c < 4; c++) {
            Tree t = m.trees[i][c]; int k = 0;
            while (t.feat[k] >= 0) {
                double v = x[t.feat[k]];
                boolean left = Double.isNaN(v) ? t.missLeft[k] : v <= t.thr[k];
                k = left ? t.left[k] : t.right[k];
            }
            raw[c] += t.val[k];
        }
        double mx = Math.max(Math.max(raw[0], raw[1]), Math.max(raw[2], raw[3]));
        double[] p = new double[4];
        for (int c = 0; c < 4; c++) p[c] = Math.exp(raw[c] - mx);
        double s = ((p[0] + p[1]) + p[2]) + p[3];
        for (int c = 0; c < 4; c++) p[c] /= s;
        return p;
    }

    /** p(wake, light, deep, rem) per epoch of [firstE, firstE + 30 nE) (firstE = start rounded up to 30 s) from the night's inputs; null without trees. */
    static double[][] stageProba(long start, long end, long[] ts, double[] hr, double[] gx, double[] gy, double[] gz, double[] bt, double[] brr) {
        Model m = model();
        if (m == null) return null;
        double[][] Z = matrix(raw(start, end, ts, hr, gx, gy, gz, bt, brr));
        double[][] out = new double[Z.length][];
        double[] x = new double[m.col.length];
        for (int k = 0; k < Z.length; k++) {
            for (int j = 0; j < x.length; j++) x[j] = m.col[j] < 0 ? Double.NaN : Z[k][m.col[j]];
            double[] p = proba(m, x);
            out[k] = new double[] {p[3], p[2], p[0], p[1]};                  // SL3 (deep, rem, light, wake) -> W, L, D, R
        }
        return out;
    }

    // ------------------------------------------------------------------ numpy arithmetic
    static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    /** numpy's pairwise float64 sum of a[off, off + n) (umath pairwise_sum: under 8 a plain loop, up to 128 eight accumulators, above that halves). */
    static double npsum(double[] a, int off, int n) {
        if (n < 8) { double r = 0.0; for (int i = 0; i < n; i++) r += a[off + i]; return r; }
        if (n <= 128) {
            double r0 = a[off], r1 = a[off + 1], r2 = a[off + 2], r3 = a[off + 3], r4 = a[off + 4], r5 = a[off + 5], r6 = a[off + 6], r7 = a[off + 7];
            int i, lim = n - (n % 8);
            for (i = 8; i < lim; i += 8) {
                r0 += a[off + i]; r1 += a[off + i + 1]; r2 += a[off + i + 2]; r3 += a[off + i + 3];
                r4 += a[off + i + 4]; r5 += a[off + i + 5]; r6 += a[off + i + 6]; r7 += a[off + i + 7];
            }
            double r = ((r0 + r1) + (r2 + r3)) + ((r4 + r5) + (r6 + r7));
            for (; i < n; i++) r += a[off + i];
            return r;
        }
        int n2 = n / 2; n2 -= n2 % 8;
        return npsum(a, off, n2) + npsum(a, off + n2, n - n2);
    }

    static double npmean(double[] a, int off, int n) { return npsum(a, off, n) / n; }

    /** numpy std (population): mean by the pairwise sum, then the pairwise sum of squared deviations / n, square root. */
    static double npstd(double[] a, int off, int n) {
        double m = npmean(a, off, n); double[] d = new double[n];
        for (int i = 0; i < n; i++) { double v = a[off + i] - m; d[i] = v * v; }
        return Math.sqrt(npsum(d, 0, n) / n);
    }

    /** count of a[i] < v in a[0, n) (numpy searchsorted 'left'). */
    static int lowerBound(double[] a, int n, double v) { int lo = 0, hi = n; while (lo < hi) { int mid = (lo + hi) >>> 1; if (a[mid] < v) lo = mid + 1; else hi = mid; } return lo; }

    /** numpy median of s[0, n) (sorted): middle value, or the mean of the two middle values. */
    static double medianSorted(double[] s, int n) { return n % 2 == 1 ? s[n / 2] : (s[n / 2 - 1] + s[n / 2]) / 2.0; }

    /** numpy percentile, method 'linear' (its _lerp form), q as a fraction; s sorted, n >= 1. */
    static double percentile(double[] s, int n, double q) {
        double vi = (n - 1) * q; int lo = (int) Math.floor(vi); double g = vi - lo; int hi = Math.min(lo + 1, n - 1);
        double a = s[lo], b = s[hi], d = b - a;
        return g >= 0.5 ? b - d * (1 - g) : a + d * g;
    }

    // ------------------------------------------------------------------ raw features (sl3_feat.features on the V3 night grid)
    /** [epoch][RAW] for the epochs from ceil(start / 30) x 30 (as SleepStagerV3.features). Seconds: first occurrence of each wins; heart rate over 30 bpm;
     *  gravity only where all three axes are finite; beats = times (s) and intervals (ms) as given (cleaned here as SL3 does). */
    static double[][] raw(long start0, long end0, long[] ts0, double[] hr0, double[] gx0, double[] gy0, double[] gz0, double[] bt0, double[] brr0) {
        long start = ((start0 + 29) / 30) * 30;
        int E = (int) Math.max(0, (end0 - start + 29) / 30);
        long end = start + 30L * E;
        double[][] X = new double[E][RAW.length];
        for (double[] r : X) Arrays.fill(r, Double.NaN);
        if (E == 0) return X;
        // ---- seconds: sorted, first occurrence of each second (np.unique return_index, stable)
        int nts = ts0 == null ? 0 : ts0.length;
        int[] keep = new int[nts]; int n = 0;
        boolean sorted = true; for (int i = 1; i < nts; i++) if (ts0[i] < ts0[i - 1]) { sorted = false; break; }
        if (sorted) { for (int i = 0; i < nts; i++) if (n == 0 || ts0[i] != ts0[keep[n - 1]]) keep[n++] = i; }
        else {
            Integer[] ord = new Integer[nts]; for (int i = 0; i < nts; i++) ord[i] = i;
            final long[] tsf = ts0;
            Arrays.sort(ord, new java.util.Comparator<Integer>() { @Override public int compare(Integer a, Integer b) { return Long.compare(tsf[a], tsf[b]); } });
            for (int i = 0; i < nts; i++) if (n == 0 || ts0[ord[i]] != ts0[keep[n - 1]]) keep[n++] = ord[i];
        }
        long[] t = new long[n]; double[] hr = new double[n], gxs = new double[n], gys = new double[n], gzs = new double[n];
        boolean anyG = false;
        for (int i = 0; i < n; i++) {
            int j = keep[i]; t[i] = ts0[j];
            double h = hr0 == null ? Double.NaN : hr0[j]; hr[i] = fin(h) && h > 30 ? h : Double.NaN;
            double a = gx0 == null ? Double.NaN : gx0[j], b = gy0 == null ? Double.NaN : gy0[j], c = gz0 == null ? Double.NaN : gz0[j];
            if (fin(a) && fin(b) && fin(c)) { gxs[i] = a; gys[i] = b; gzs[i] = c; anyG = true; } else { gxs[i] = gys[i] = gzs[i] = Double.NaN; }
        }
        double[] ec = new double[E]; for (int e = 0; e < E; e++) ec[e] = start + 30.0 * e + 15.0;
        // ---- cardiac: clean beats (300-2000 ms, then within 20 % of the median of the 11 around, ends held)
        int nb0 = bt0 == null || brr0 == null ? 0 : Math.min(bt0.length, brr0.length);
        double[] rt, rr;
        if (nb0 < 12) { rt = nb0 == 0 ? new double[0] : Arrays.copyOf(bt0, nb0); rr = nb0 == 0 ? new double[0] : Arrays.copyOf(brr0, nb0); }
        else {
            int m = 0; double[] t1 = new double[nb0], r1 = new double[nb0];
            for (int i = 0; i < nb0; i++) if (brr0[i] > 300 && brr0[i] < 2000) { t1[m] = bt0[i]; r1[m] = brr0[i]; m++; }
            double[] w = new double[11]; int k2 = 0; double[] t2 = new double[m], r2 = new double[m];
            for (int i = 0; i < m; i++) {
                for (int d = -5; d <= 5; d++) { int j = Math.min(m - 1, Math.max(0, i + d)); w[d + 5] = r1[j]; }
                Arrays.sort(w); double med = w[5];
                if (Math.abs(r1[i] - med) < 0.2 * med) { t2[k2] = t1[i]; r2[k2] = r1[i]; k2++; }
            }
            rt = Arrays.copyOf(t2, k2); rr = Arrays.copyOf(r2, k2);
        }
        int nb = rt.length;
        // ---- 4 Hz tachogram over [start - 600, end + 600): numpy interp; valid between two beats under 3 s apart
        long t0 = start - W10, t1g = end + W10;
        int G = (int) ((t1g - t0) * 4);
        double[] gyv = new double[G]; boolean[] gv = new boolean[G];
        if (nb >= 4) {
            int j = 0;
            for (int i = 0; i < G; i++) {
                double x = t0 + i * 0.25, y;
                if (x < rt[0]) y = rr[0];
                else if (x > rt[nb - 1]) y = rr[nb - 1];
                else {
                    while (j + 1 < nb && rt[j + 1] <= x) j++;
                    if (j == nb - 1 || rt[j] == x) y = rr[j];
                    else { double slope = (rr[j + 1] - rr[j]) / (rt[j + 1] - rt[j]); y = slope * (x - rt[j]) + rr[j]; }
                }
                gyv[i] = y;
                int ss = lowerBound(rt, nb, x);
                int jj = Math.min(Math.max(ss, 1), nb - 1);
                gv[i] = ss > 0 && ss < nb && (rt[jj] - rt[jj - 1]) < 3.0;
            }
        } else Arrays.fill(gyv, Double.NaN);
        boolean[] bad = new boolean[E];
        double[] h256 = hann(256), h1024 = hann(1024);
        double U256 = sumSq(h256), U1024 = sumSq(h1024);
        double[][] c256 = new double[33][], s256 = new double[33][], c1024 = new double[11][], s1024 = new double[11][];
        for (int k = 3; k <= 32; k++) { c256[k] = new double[256]; s256[k] = new double[256]; for (int i = 0; i < 256; i++) { double a = 2.0 * Math.PI * k * i / 256.0; c256[k][i] = Math.cos(a); s256[k][i] = Math.sin(a); } }
        for (int k = 1; k <= 10; k++) { c1024[k] = new double[1024]; s1024[k] = new double[1024]; for (int i = 0; i < 1024; i++) { double a = 2.0 * Math.PI * k * i / 1024.0; c1024[k][i] = Math.cos(a); s1024[k][i] = Math.sin(a); } }
        double[] Y5 = new double[1200], Y10 = new double[2400], X5 = detrendX(1200), X10 = detrendX(2400);
        double XX5 = sumSq(X5), XX10 = sumSq(X10);
        double[] tmp = new double[2400], seg = new double[1024], band = new double[32];
        for (int e = 0; e < E; e++) {
            int a5 = (int) ((ec[e] - W5 / 2.0 - t0) * FS);
            int cnt = 0; for (int i = 0; i < 1200; i++) if (gv[clip(a5 + i, G)]) cnt++;
            double cov5 = cnt / 1200.0; bad[e] = cov5 < 0.6;
            X[e][15] = cov5;
            if (bad[e]) continue;
            fillWindow(gyv, gv, G, a5, Y5, nb > 0, tmp);
            detrend(Y5, X5, XX5, tmp);
            double[] P = welch(Y5, 256, h256, U256, c256, s256, 3, 32, seg);
            System.arraycopy(P, 3, band, 0, 7); double lf = npsum(band, 0, 7) * (1.0 / 64.0);
            System.arraycopy(P, 10, band, 0, 16); double hf = npsum(band, 0, 16) * (1.0 / 64.0);
            int pk = 7; double pmax = P[7];
            for (int k = 8; k <= 32; k++) if (P[k] > pmax) { pmax = P[k]; pk = k; }
            System.arraycopy(P, 7, band, 0, 26); double pmean = npsum(band, 0, 26) / 26.0;
            int a10 = (int) ((ec[e] - W10 / 2.0 - t0) * FS);
            fillWindow(gyv, gv, G, a10, Y10, nb > 0, tmp);
            detrend(Y10, X10, XX10, tmp);
            double[] P10 = welch(Y10, 1024, h1024, U1024, c1024, s1024, 1, 10, seg);
            System.arraycopy(P10, 1, band, 0, 10); double vlf = npsum(band, 0, 10) * (1.0 / 256.0);
            X[e][6] = Math.log(lf + 1); X[e][7] = Math.log(hf + 1); X[e][8] = Math.log((lf + 1) / (hf + 1)); X[e][9] = hf / (lf + hf + 1e-9);
            X[e][10] = Math.log(vlf + 1); X[e][11] = (pk / 64.0) * 60.0; X[e][12] = Math.log(pmax / Math.max(pmean, 1e-12));
        }
        // ---- time domain, DFA, SampEn from the beats; heart rate from the beats in the epoch
        double[] hrb = new double[E]; Arrays.fill(hrb, Double.NaN);
        double[] dd = new double[nb];
        for (int e = 0; e < E; e++) {
            int j0 = lowerBound(rt, nb, ec[e] - 15.0), j1 = lowerBound(rt, nb, ec[e] + 15.0);
            if (j1 - j0 >= 5) hrb[e] = 60000.0 / npmean(rr, j0, j1 - j0);
            int i0 = lowerBound(rt, nb, ec[e] - W5 / 2.0), i1 = lowerBound(rt, nb, ec[e] + W5 / 2.0);
            if (bad[e] || i1 - i0 < 60) continue;
            int L = i1 - i0;
            X[e][2] = npmean(rr, i0, L);
            X[e][3] = Math.log(npstd(rr, i0, L));
            int nd = 0, n20 = 0;
            for (int i = i0 + 1; i < i1; i++) if (rt[i] - rt[i - 1] < 2.5) { double d = rr[i] - rr[i - 1]; dd[nd++] = d; if (Math.abs(d) > 20) n20++; }
            if (nd > 30) {
                for (int i = 0; i < nd; i++) dd[i] = dd[i] * dd[i];
                X[e][4] = Math.log(Math.sqrt(npsum(dd, 0, nd) / nd)); X[e][5] = (double) n20 / nd;
            }
            X[e][13] = dfaA1(rr, i0, i1);
            X[e][14] = sampEn(rr, i0, i1);
        }
        double[] hs = new double[E]; long[] hc = new long[E];
        for (int i = 0; i < n; i++) {
            long ie = Math.floorDiv(t[i] - start, 30L);
            if (ie < 0 || ie >= E || !fin(hr[i])) continue;
            hs[(int) ie] += hr[i]; hc[(int) ie]++;
        }
        double[] hrE = new double[E];
        for (int e = 0; e < E; e++) hrE[e] = fin(hrb[e]) ? hrb[e] : (hc[e] > 0 ? hs[e] / Math.max(hc[e], 1) : Double.NaN);
        double[] v10 = new double[10];
        for (int e = 0; e < E; e++) {
            X[e][0] = hrE[e];
            int a = Math.max(0, e - 4), b = Math.min(E, e + 6), m = 0;
            for (int j = a; j < b; j++) if (fin(hrE[j])) v10[m++] = hrE[j];
            if (m >= 4) X[e][1] = npstd(v10, 0, m);
        }
        // ---- motion (1-s gravity)
        if (anyG) {
            double[] jerk = new double[n]; if (n > 0) jerk[0] = Double.NaN;
            for (int i = 1; i < n; i++) {
                double dx = gxs[i] - gxs[i - 1], dy = gys[i] - gys[i - 1], dz = gzs[i] - gzs[i - 1];
                jerk[i] = Math.sqrt((dx * dx + dy * dy) + dz * dz);
            }
            int[] ie = new int[n]; boolean[] inr = new boolean[n];
            for (int i = 0; i < n; i++) { long q = Math.floorDiv(t[i] - start, 30L); inr[i] = q >= 0 && q < E; ie[i] = (int) q; }
            int nok = 0; double[] okj = new double[n];
            for (int i = 0; i < n; i++) if (fin(jerk[i]) && inr[i]) okj[nok++] = jerk[i];
            double thr = 0.01;
            if (nok > 0) { Arrays.sort(okj, 0, nok); thr = Math.max(medianSorted(okj, nok) * 10.0, 0.01); }
            double[] act = new double[E], jm = new double[E], nmov = new double[E], gsx = new double[E], gsy = new double[E], gsz = new double[E]; long[] gc = new long[E];
            for (int i = 0; i < n; i++) {
                if (!inr[i]) continue;
                int e = ie[i];
                if (fin(jerk[i])) {
                    act[e] += Math.min(jerk[i], 1.0);
                    if (jerk[i] > thr) nmov[e] += 1;
                    if (jerk[i] > jm[e]) jm[e] = jerk[i];
                }
                if (fin(gxs[i])) { gsx[e] += gxs[i]; gsy[e] += gys[i]; gsz[e] += gzs[i]; gc[e]++; }
            }
            double[][] un = new double[E][3];
            for (int e = 0; e < E; e++) {
                double c = Math.max(gc[e], 1), x = gsx[e] / c, y = gsy[e] / c, z = gsz[e] / c;
                double nn = Math.max(Math.sqrt((x * x + y * y) + z * z), 1e-9);
                un[e][0] = x / nn; un[e][1] = y / nn; un[e][2] = z / nn;
            }
            double[] ang = new double[E];
            for (int e = 1; e < E; e++) {
                double d = (un[e][0] * un[e - 1][0] + un[e][1] * un[e - 1][1]) + un[e][2] * un[e - 1][2];
                d = d > 1 ? 1 : (d < -1 ? -1 : d);
                ang[e] = Math.acos(d) * (180.0 / Math.PI);
            }
            double[] since = new double[E], until = new double[E]; double last = -1e9;
            for (int e = 0; e < E; e++) { if (nmov[e] > 0 || ang[e] > 10) last = e; since[e] = Math.min(e - last, 120); }
            last = 1e9;
            for (int e = E - 1; e >= 0; e--) { if (nmov[e] > 0 || ang[e] > 10) last = e; until[e] = Math.min(last - e, 120); }
            for (int e = 0; e < E; e++) {
                if (gc[e] == 0) continue;
                double aw = 0; for (int j = Math.max(0, e - 10); j <= Math.min(E - 1, e + 10); j++) aw += nmov[j];
                X[e][16] = Math.log1p(act[e] * 100); X[e][17] = Math.log1p(jm[e] * 100); X[e][18] = ang[e];
                X[e][19] = log1pInt(since[e]); X[e][20] = log1pInt(until[e]); X[e][21] = log1pInt(aw);
            }
        }
        // skin_z / skin_slope stay NaN: no skin temperature on the bench, the trees never use them
        for (double[] r : X) for (int j = 0; j < r.length; j++) if (!fin(r[j])) r[j] = Double.NaN;
        return X;
    }

    private static int clip(int i, int G) { return i < 0 ? 0 : (i > G - 1 ? G - 1 : i); }

    private static double sumSq(double[] h) { double[] q = new double[h.length]; for (int i = 0; i < h.length; i++) q[i] = h[i] * h[i]; return npsum(q, 0, q.length); }

    /** = numpy.hanning(M): 0.5 + 0.5 cos(pi n / (M - 1)), n = 1 - M, 3 - M, .. M - 1. */
    static double[] hann(int M) { double[] h = new double[M]; for (int i = 0; i < M; i++) h[i] = 0.5 + 0.5 * Math.cos(Math.PI * (1 - M + 2 * i) / (M - 1)); return h; }

    private static double[] detrendX(int L) { double[] x = new double[L]; double c = (L - 1) / 2.0; for (int i = 0; i < L; i++) x[i] = i - c; return x; }

    /** The window's tachogram: valid samples, gaps filled with the mean of the valid ones (numpy nanmean; 0 when none or no beats at all). */
    private static void fillWindow(double[] gy, boolean[] gv, int G, int a, double[] Y, boolean haveBeats, double[] tmp) {
        int L = Y.length, c = 0;
        for (int i = 0; i < L; i++) { int k = clip(a + i, G); if (gv[k]) { tmp[i] = gy[k]; c++; } else tmp[i] = 0.0; }
        double m = haveBeats && c > 0 ? npsum(tmp, 0, L) / c : Double.NaN;
        for (int i = 0; i < L; i++) { int k = clip(a + i, G); double v = gv[k] ? gy[k] : m; Y[i] = fin(v) ? v : 0.0; }
    }

    /** sl3_feat._detrend: Y - mean - b x, b = sum(Y x) / sum(x x), x centred (pairwise sums). */
    private static void detrend(double[] Y, double[] x, double xx, double[] tmp) {
        int L = Y.length;
        for (int i = 0; i < L; i++) tmp[i] = Y[i] * x[i];
        double b = npsum(tmp, 0, L) / xx, m = npsum(Y, 0, L) / L;
        for (int i = 0; i < L; i++) Y[i] = (Y[i] - m) - b * x[i];
    }

    /** Welch PSD (Hann nseg, 50 % overlap, per-segment mean removed, |Z|^2 / (fs U), one-sided) at bins k0..k1 only (direct DFT). */
    private static double[] welch(double[] Y, int nseg, double[] h, double U, double[][] cs, double[][] sn, int k0, int k1, double[] z) {
        double[] P = new double[k1 + 1]; int ns = 0;
        for (int s = 0; s + nseg <= Y.length; s += nseg / 2) {
            double m = npsum(Y, s, nseg) / nseg;
            for (int i = 0; i < nseg; i++) z[i] = (Y[s + i] - m) * h[i];
            for (int k = k0; k <= k1; k++) {
                double re = 0, im = 0; double[] ck = cs[k], sk = sn[k];
                for (int i = 0; i < nseg; i++) { re += z[i] * ck[i]; im -= z[i] * sk[i]; }
                double a = Math.hypot(re, im);
                P[k] += (a * a) / (FS * U);
            }
            ns++;
        }
        for (int k = k0; k <= k1; k++) { P[k] /= ns; if (k >= 1 && k < nseg / 2) P[k] *= 2; }
        return P;
    }

    /** DFA alpha1 (scales 4..16) of rr[from, to) as sl3_feat._dfa_a1; NaN under 64 beats or a zero fluctuation. */
    static double dfaA1(double[] rr, int from, int to) {
        int n = to - from; if (n < 64) return Double.NaN;
        double m = npmean(rr, from, n); double[] y = new double[n]; double c = 0;
        for (int i = 0; i < n; i++) { c += rr[from + i] - m; y[i] = c; }
        double[] lx = new double[13], ly = new double[13];
        double[] tt = new double[16], row = new double[16], res = new double[n];
        for (int si = 0; si < 13; si++) {
            int s = 4 + si, k = n / s;
            for (int j = 0; j < s; j++) { tt[j] = j - (s - 1) / 2.0; row[j] = tt[j] * tt[j]; }
            double stt = npsum(row, 0, s);
            int q = 0;
            for (int b = 0; b < k; b++) {
                for (int j = 0; j < s; j++) row[j] = y[b * s + j] * tt[j];
                double bb = npsum(row, 0, s) / stt, a = npsum(y, b * s, s) / s;
                for (int j = 0; j < s; j++) { double r = (y[b * s + j] - a) - bb * tt[j]; res[q++] = r * r; }
            }
            double F = Math.sqrt(npsum(res, 0, q) / q);
            if (!(F > 0)) return Double.NaN;
            lx[si] = Math.log(s); ly[si] = Math.log(F);
        }
        double mx = 0, my = 0; for (int i = 0; i < 13; i++) { mx += lx[i]; my += ly[i]; } mx /= 13; my /= 13;
        double sxy = 0, sxx = 0; for (int i = 0; i < 13; i++) { sxy += (lx[i] - mx) * (ly[i] - my); sxx += (lx[i] - mx) * (lx[i] - mx); }
        return sxy / sxx;
    }

    /** Sample entropy (m 2, r 0.2 SD, first 300 beats) of rr[from, to) as sl3_feat._sampen; NaN under 60 beats. */
    static double sampEn(double[] rr, int from, int to) {
        int n = to - from; if (n < 60) return Double.NaN;
        n = Math.min(n, 300);
        double r = 0.2 * npstd(rr, from, n);
        if (!(r > 0)) return Double.NaN;
        int nt = n - 2; long B = 0, A = 0;
        for (int i = 0; i < nt; i++) {
            double xi0 = rr[from + i], xi1 = rr[from + i + 1], xi2 = rr[from + i + 2];
            for (int j = i + 1; j < nt; j++) {
                double d2 = Math.max(Math.abs(xi0 - rr[from + j]), Math.abs(xi1 - rr[from + j + 1]));
                if (d2 <= r) { B++; if (Math.max(d2, Math.abs(xi2 - rr[from + j + 2])) <= r) A++; }
            }
        }
        if (A <= 0 || B <= 0) return Double.NaN;
        return -Math.log((A / 2.0) / (B / 2.0));
    }

    // ------------------------------------------------------------------ per-night normalisation + context (sl3_feat.normalise)
    static String[] names() {
        String[] out = new String[RAW.length + 3 * CTX.length + 1]; int k = 0;
        for (String s : RAW) out[k++] = s;
        for (String s : CTX) { out[k++] = s + "_m5"; out[k++] = s + "_m20"; out[k++] = s + "_d60"; }
        out[k] = "resp_var";
        return out;
    }

    static int idx(String n) { for (int i = 0; i < RAW.length; i++) if (RAW[i].equals(n)) return i; return -1; }

    /** [epoch][names()]: physiological columns as (v - night median) / night IQR (20 values or more), then for CTX the +-5 / +-20-epoch means and the value
     *  minus its +-60-epoch median, then the SD of the breathing rate over +-5 epochs (5 values or more). */
    static double[][] matrix(double[][] X0) {
        int E = X0.length, F = RAW.length;
        double[][] X = new double[E][]; for (int e = 0; e < E; e++) X[e] = X0[e].clone();
        double[] v = new double[E];
        for (String nmz : ZCOLS) {
            int j = idx(nmz), m = 0;
            for (int e = 0; e < E; e++) if (fin(X[e][j])) v[m++] = X[e][j];
            if (m < 20) continue;
            Arrays.sort(v, 0, m);
            double med = medianSorted(v, m);
            double iqr = percentile(v, m, 0.75) - percentile(v, m, 0.25); if (iqr == 0) iqr = 1.0;
            for (int e = 0; e < E; e++) X[e][j] = (X[e][j] - med) / iqr;
        }
        double[][] out = new double[E][F + 3 * CTX.length + 1];
        for (int e = 0; e < E; e++) System.arraycopy(X[e], 0, out[e], 0, F);
        int c = F;
        for (String nmc : CTX) {
            int j = idx(nmc); double[] col = new double[E]; for (int e = 0; e < E; e++) col[e] = X[e][j];
            double[] m5 = rmean(col, 11), m20 = rmean(col, 41), md = rmed(col, 121);
            for (int e = 0; e < E; e++) { out[e][c] = m5[e]; out[e][c + 1] = m20[e]; out[e][c + 2] = col[e] - md[e]; }
            c += 3;
        }
        int jr = idx("resp_f"); double[] w = new double[11];
        for (int e = 0; e < E; e++) {
            int m = 0; for (int i = Math.max(0, e - 5); i < Math.min(E, e + 6); i++) if (fin(X[i][jr])) w[m++] = X[i][jr];
            out[e][c] = m >= 5 ? npstd(w, 0, m) : Double.NaN;
        }
        return out;
    }

    /** sl3_feat.normalise rmean: numpy.convolve(where(finite, v, 0), ones(w), 'same') / count of finite, NaN where none. The window sums follow numpy's
     *  correlate: under 16 values a plain loop, from 16 the OpenBLAS Haswell ddot order (ddotSum; = numpy on the bench machine, SL11c check 80,000 / 80,000). */
    private static double[] rmean(double[] v, int w) {
        int E = v.length, h = w / 2; double[] o = new double[E]; double[] z = new double[E];
        for (int i = 0; i < E; i++) z[i] = fin(v[i]) ? v[i] : 0.0;
        for (int e = 0; e < E; e++) {
            int a = Math.max(0, e - h), b = Math.min(E - 1, e + h), c = 0;
            for (int i = a; i <= b; i++) if (fin(v[i])) c++;
            o[e] = c > 0 ? ddotSum(z, a, b - a + 1) / c : Double.NaN;
        }
        return o;
    }

    /** Sum of a[off, off + n) in OpenBLAS's x86-64 Haswell ddot order (y = 1): whole blocks of 16 into four 4-lane accumulators, each folded high half onto low half,
     *  the four added in pairs, the two lanes added; then the rest one by one. Under 16: a plain loop. */
    static double ddotSum(double[] a, int off, int n) {
        int n1 = n & -16; double dot = 0.0;
        if (n1 > 0) {
            double[][] A = new double[4][4];
            for (int i = 0; i < n1; i += 16) for (int q = 0; q < 4; q++) for (int l = 0; l < 4; l++) A[q][l] += a[off + i + 4 * q + l];
            double p00 = A[0][0] + A[0][2], p01 = A[0][1] + A[0][3], p10 = A[1][0] + A[1][2], p11 = A[1][1] + A[1][3];
            double p20 = A[2][0] + A[2][2], p21 = A[2][1] + A[2][3], p30 = A[3][0] + A[3][2], p31 = A[3][1] + A[3][3];
            double q0 = (p00 + p10) + (p20 + p30), q1 = (p01 + p11) + (p21 + p31);
            dot = q0 + q1;
        }
        for (int i = n1; i < n; i++) dot += a[off + i];
        return dot;
    }

    private static double[] rmed(double[] v, int w) {
        int E = v.length, h = w / 2; double[] o = new double[E]; double[] buf = new double[w];
        for (int e = 0; e < E; e++) {
            int c = 0; for (int i = Math.max(0, e - h); i <= Math.min(E - 1, e + h); i++) if (fin(v[i])) buf[c++] = v[i];
            if (c == 0) { o[e] = Double.NaN; continue; }
            Arrays.sort(buf, 0, c); o[e] = medianSorted(buf, c);
        }
        return o;
    }
}
