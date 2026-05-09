package com.skillshare.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillshare.dto.CourseOrderPreviewDTO;
import com.skillshare.dto.CourseOrderDetailDTO;
import com.skillshare.dto.CourseOrderListItemDTO;
import com.skillshare.dto.Result;
import com.skillshare.entity.Course;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.LessonBooking;
import com.skillshare.entity.TimeSlot;
import com.skillshare.mapper.CourseOrderMapper;
import com.skillshare.mapper.LessonBookingMapper;
import com.skillshare.service.ICourseService;
import com.skillshare.service.IFlashCourseService;
import com.skillshare.service.ICourseOrderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.service.ITalentService;
import com.skillshare.service.IUserCourseService;
import com.skillshare.service.IWalletService;
import com.skillshare.service.ITimeSlotService;
import com.skillshare.utils.RedisIdWorker;
import com.skillshare.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.aop.framework.AopContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.RedisStreamCommands;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.skillshare.utils.RedisConstants.FLASH_COURSE_ORDER_STREAM;
import static com.skillshare.utils.RedisConstants.FLASH_COURSE_ORDER_USER_SET_KEY;
import static com.skillshare.utils.RedisConstants.FLASH_COURSE_STOCK_KEY;
import static com.skillshare.utils.SystemConstants.ORDER_STATUS_PAID;
import static com.skillshare.utils.SystemConstants.ORDER_STATUS_PENDING_PAYMENT;
import static com.skillshare.utils.SystemConstants.ORDER_STATUS_CANCELLED;
import static com.skillshare.utils.SystemConstants.ORDER_STATUS_REFUNDED;
import static com.skillshare.utils.SystemConstants.ORDER_STATUS_BOOKED;
import static com.skillshare.utils.SystemConstants.ORDER_STATUS_COMPLETED;
import static com.skillshare.utils.SystemConstants.BOOKING_CANCELLED;
import static com.skillshare.utils.SystemConstants.TRANSACTION_TYPE_REFUND;

/**
 * <p>
 * 闂傚倸鍊峰ù鍥х暦閸偅鍙忛柡澶嬪殮濞差亜围闁糕剝蓱閻濋攱绻涚€电孝妞ゆ垵鎳橀幃鈥斥攽鐎ｎ偆鍘惧┑鐐存綑椤戝棗鈻嶉崱妞绘斀妞ゆ牗鍝庨崑銏ゆ煛鐏炵偓绀夌紒鐘崇洴瀵挳鎮欓幇鈺佺伄缂佽鲸甯￠崺鈧?闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢敂钘変罕闂佺硶鍓濋悷褔鎯岄幘缁樺€垫繛鎴烆伆閹达箑鐭楅煫鍥ㄧ⊕閻撶喖鏌￠崘銊﹀偍闁逞屽厴閸嬫捇姊虹粙娆惧剱闁圭懓娲ら悾鐑芥倻缁涘鏅ｉ梺缁樺姉婢ф宕哄☉娆庣箚闁靛牆娲ゅ暩闂佺顑嗙粙鎴犲弲闂侀潧艌閺呮粓宕? * </p>
 *
 * @author 闂傚倸鍊搁崐鐑芥倿閿曞倸纾跨€规洖娲﹀畷鏌ユ煙闁箑寮炬繛鍫滅矙閺岀喖姊荤€靛壊妲紓?
 * @since 2021-12-22
 */
@Slf4j
@Service
public class CourseOrderServiceImpl extends ServiceImpl<CourseOrderMapper, CourseOrder> implements ICourseOrderService {

    @Resource
    private IFlashCourseService flashCourseService;
    @Resource
    private RedisIdWorker redisIdWorker;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RedissonClient redissonClient;
    @Resource
    private ICourseService courseService;
    @Resource
    private ITalentService talentService;
    @Resource
    private IWalletService walletService;
    @Resource
    private IUserCourseService userCourseService;
    @Resource
    private LessonBookingMapper lessonBookingMapper;
    @Resource
    private ITimeSlotService timeSlotService;

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    private static final ExecutorService FLASH_COURSE_ORDER_EXECUTOR = Executors.newSingleThreadExecutor();
    private volatile boolean running = true;
    private volatile Thread orderStartupThread;
    private static final String ORDER_CONSUMER_GROUP = "g1";
    /**
     * 婵犵數濮烽弫鎼佸磻閻愬搫鍨傞柛顐ｆ礀缁犳彃霉閿濆懎顥忔繛瀛樼墵閺屾洘绻涜濡鐨梻鍌欐祰濞夋洟宕伴幘瀛樺弿閻庨潧鎽滅壕濂告煃閸濆嫬鈧埖绂嶅鍫熺厸鐎广儱鍟俊鍧楁煃閽樺妯€闁哄矉缍侀弫鍌滄嫚閸欏褰庨梻浣告惈閼活垳绮旂憴鍕箚闁绘垼濮ら弲婊堟煕閹炬鎳庣敮搴ｇ磽閸屾艾鈧兘姊藉澶婄鐎广儱顦伴崑鍌炴煥閻斿搫孝缂佺姵鐗曢湁闁绘ê妯婇崕蹇涘箚閻斿吋鈷戦悗鍦У閵嗗啴鏌ｉ幒鐐电暤妞ゃ垺妫冮幃銏ゅ礂鐏忔牗瀚奸梻浣告啞缁嬫垿鏁冮妶澶婂惞妞ゆ帒瀚悡鏇㈡煏婵炲灝鈧洖鐣甸崱姗嗘闁绘劖褰冮弳娆撴懚閺嶎厽鐓曟繛鎴濆船閺嬫稒绻涢崼鐔虹煀妞ゎ亜鍟存俊鍫曞川椤栨粠鍞堕梺璇插閸戝綊宕滃┑瀣勭兘宕熼鐔告杸闂佺粯锕╅崰鏍倶鏉堛劎绠惧璺侯儑閵嗘帡鏌嶈閸撴岸宕欒ぐ鎺戦棷闁挎繂顦卞畵?pending-list闂傚倸鍊搁崐鐑芥嚄閸洖纾婚柕濞炬櫅绾惧潡鏌ょ喊鍗炲鐎规洘鐓￠弻鐔兼焽閿曗偓閺嬬喐銇勯锝嗙缂佺粯绻堝Λ鍐ㄢ槈濞嗗浚妲卞┑鐐茬摠閸ゅ酣宕愰弽顐ｅ床婵炴垯鍨归獮銏′繆椤栨繍鍤欑痪鏉跨Т閳规垿鎮欓崣澶婃珴闂侀€炲苯澧柣鎾冲閹棃濡搁妷褍鈧偤姊洪棃娴ゆ盯宕ㄩ娑欑槖闂傚倷娴囬褎顨ラ幖浣瑰€舵慨妯挎硾閽冪喖鏌曟繛鐐珔闁绘挴鈧剚鐔嗛柤鎼佹涧婵洭姊洪崡鐐村枠闁哄被鍔岄埞鎴﹀幢濡儤顏ら梻渚€鈧偛鑻晶濠氭煕濞嗗繐鏆ｇ€殿喖顭锋俊鑸靛緞婵犲嫰鐛撻梻浣告贡椤牊顨ョ粙搴撴瀺闁挎繂顦伴埛鎴︽偣閸ワ絺鍋撻搹顐や憾婵犵數鍋涘鍓佸垝鎼淬劌绀嗛柟鐑樺灍閺嬪酣鏌熼幆褏锛嶆い锔哄姂濮婃椽鎳栭埞鐐珱闂佸憡鎸婚懝鎹愵暰闁瑰吋鐣崝宥夊煕?     * 婵犵數濮烽弫鍛婃叏娴兼潙鍨傚┑鍌滎焾閺勩儵鏌″搴″箺闁搞倕鑻灃闁挎繂鎳庨弳鐐烘煕鐎ｅ吀閭柡灞剧洴瀵挳濡搁妷銉骄闂備浇宕甸崰搴ｇ礊婵犲洤绠栨俊銈呮噺閺呮煡骞栫划鐟板⒉闁诲繐鐗撳娲川婵犲啰鍘介梺绋块绾绢厼危閹版澘绠婚悹鍥皺椤︺劑姊虹€圭姵銆冮柤鍐插缁﹪鎮滈懞銉ヤ画濠电姴锕ら幊搴ㄣ€傛總鍛婄厽闁圭虎鍨崑鎾诲箛娴ｅ憡顓块梻渚€娼ц墝闁哄懏绮撻幃鐐电磼濡偐顔曢梺鐟邦嚟閸嬬喖鎯岀仦淇变簻闁挎柨鐏濆畵鍡樻叏婵犲啯銇濈€规洏鍔嶇换婵嬪礋椤掆偓濞呇囨⒒娴ｈ鍋犻柛鏂跨焸閹儵鎮℃惔锝嗘闂侀潧绻堥崐鏇炴纯闂備焦鎮堕崕顕€寮插┑瀣櫖?+ XCLAIM 闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢敂钘変罕闂佺硶鍓濈粙鎴犵不鐟欏嫨浜滈柟鏉垮閻ｉ亶鏌￠崟鈺佸姕濞ｅ洤锕俊鍫曞川椤斿吋顏￠梻浣告惈閹峰宕滃☉銏犵劦妞ゆ巻鍋撻柛妯荤矒瀹曟垿骞樼紒妯煎幈闂佽婢橀崥鈧紒銊ㄥГ閵囧嫰寮埀顒勫礉濞嗗浚娼栫紓浣股戞刊鎾煟閻旂顥嬬紒浣哄厴濮婃椽宕楅崗绗轰户闂佹悶鍔忓▔娑㈡偩閻戣棄顫呴柣姗嗗亝椤秹姊洪棃娑氱畾闁逞屽墲濞呮洟鎮鹃娑氱瘈婵炲牆鐏濋弸鐔兼煥濮樻墎鍋撶憴鍕闁告挻纰嶇粚杈ㄧ節閸愵亶娴勯柣搴秵閸嬪棝宕㈤崡鐐╂斀閹烘娊宕愰幘缁樺€块柨鏂垮⒔閻棝鏌嶈閸撶喎顫忛崫鍕懷囧炊瑜夐崑鎾诲即閻橆偄浜炬慨妯煎帶楠炴绱掗鍛籍闁诡喓鍨婚幃浼村灳閸忓懎顥氶梻浣瑰缁诲倻鑺遍懖鈺勫С濠电姵纰嶉崑锝吤归敐鍛础闁告瑢鍋撴繝娈垮枛閿曘倝鈥﹀畡鎵殾濠靛倻顭堥～鍛存煟濡紮鍏紓宥勭窔瀵顓奸崼顐ｎ€囬梻浣侯焾妤犳悂骞夐敓鐘茬闁告稒娼欑粻鐢告煙閸濆嫮孝妞?     */
    private static final String ORDER_CONSUMER_NAME = "c1";
    private static final Duration CLAIM_MIN_IDLE = Duration.ofSeconds(30);
    private static final long CLAIM_SCAN_INTERVAL_MS = 60_000L;

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        if (!running || orderStartupThread != null) {
            return;
        }
        // 闂傚倷娴囬褍霉閻戣棄纾婚柨婵嗩槸绾惧綊鏌″搴″箹缁炬儳娼￠弻銈吤圭€ｎ偅鐝曢悗瑙勬礀瀵墎鎹㈠┑鍥╃瘈闁稿本绮岄。娲煟閻斿摜鎳曢梻鍕婵＄敻宕熼姘敤闂侀潧顭堥崝宀勊夊┑瀣仩婵ê宕弸搴ㄦ煃鐟欏嫬鐏撮柟顔界懇瀵爼骞嬮悩杈ㄦ▕闂傚倷鑳剁划顖炪€冮崱娑樼婵炲棗绻掗弳锔炬喐閻楀牆绗掔痪鎯с偢閺岋綁骞囬鐔虹▏濠电偛鐗嗛惌鍌氼潖濞差亜宸濆┑鐘辫兌缁讳線姊洪幖鐐插婵犮垺锕㈤崺銏ゅ箻缂佹ê浜归梺姹囧灮閺佹悂鏁嶅鍫熺厽閹兼惌鍨崇粔闈浢瑰鍐煟鐎规洘娲栭…銊╁川椤栨粣绱查梺鍝勵槸閻楀嫰宕濇惔锝囦笉婵☆垵宕电粻楣冩煙鐎电校闁哄棭鍓氶妵鍕閿涘嫭鍣伴梺鍦劜缁绘繃淇婇崼鏇炵倞閻犺櫣鍎ゅ▍鏍⒒閸屾瑧顦︽繝鈧柆宥呭偍鐟滄棃骞冨ú顏勎╅柕澶樺枟缂嶅孩绻濋悽闈浶ｉ柤褰掔畺瀵憡绗熼埀顒勫蓟閺囥垹閱囨繝闈涙川椤﹂亶姊虹粙娆惧剱闁圭懓娲獮鍐倻閽樺顔嗛柣蹇曞仧閻℃梹瀵奸崘顔解拻濞达絽鎲￠崯鐐烘煟閻旀潙鍔ら柟骞垮灩铻ｉ柧蹇氼潐濞堥箖姊洪棃娑辨Т闁哄應鏅犲顐㈩吋閸℃ê寮垮┑顔筋殔濡宕濋鎴掔箚闁靛牆鍊告禍楣冩⒑鐎圭姵顥夋い锔炬暬閻涱喖螣鐏忔牕浜炬繛鎴烆伆閹达箑闂紒灞界is闂傚倸鍊风粈渚€骞栭位鍥敃閿曗偓閻ょ偓绻濋棃娑卞剰缁炬儳顭烽弻锝夊箛椤掑倷绮甸梺鍝勬缁捇寮婚埄鍐ㄧ窞閻庯綆浜為崝鎼佹⒑閸濄儱鏋庨柟铏耿瀵鎮㈤搹鍦紲濠碘槅鍨靛▍锝夋偡閵娿儮鏀介柣鎰级閸ｆ椽鏌ｉ悢鏉戝姦闁炽儻濡囬幑鍕Ω閿曗偓绾绢垶姊虹紒妯虹仸閽冮亶鏌熼鐣屾噰婵?
        Thread t = new Thread(() -> {
            try {
                // 缂傚倸鍊搁崐鎼佸磹閻戣姤鍊块柨鏂垮⒔閻瑩鏌熷▎陇顕уú顓€佸☉姗嗙叆闁告洟娼ф禒?15 缂傚倸鍊搁崐鎼佸磹妞嬪海鐭嗗〒姘ｅ亾閽樻繈鏌熷▓鍨灍闁哄棙绮嶉妵鍕疀閹炬惌妫″銈庡亝濞叉鎹㈠┑瀣棃婵炴垶鑹鹃·鈧梻浣侯焾缁绘垹鍒掑澶娢﹂柛鏇ㄥ灠缁秹鏌涢妷鎴濆暞閸庮亞绱撻崒娆掑厡濠殿喖纾崚鎺戔枎閹捐泛绁﹂梺鍝勭▉閸嬧偓闁稿鎸搁埥澶娾枍閾忣偄鐏撮柛鈺傜洴楠炴帒螖娴ｅ搫骞愬┑鐐舵彧缂嶄礁顭囪閸┾偓妞ゆ帊绶″▓婊堟煕閳规儳浜炬俊鐐€栫敮鎺楀磹瑜版帒鍚归柍褜鍓熷娲礂閸忕浠ч梺鎼炲姀濞夋盯鎮鹃悜鑺ユ櫜闁割偁鍨婚弶绋库攽閻愭潙鐏︽い顓炵墣椤ゅ倸鈹戦敍鍕杭闁稿﹥鐗犻幃褍螖閸涱喖娈為梺纭咁潐閸旓箓寮?
                Thread.sleep(15000);
                if (!running) {
                    return;
                }
                log.info("闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁撻悩鑼槱閻熸粎澧楃敮鎺楀垂閸岀偞鐓熸俊銈傚亾闁绘锕畷锝堢疀濞戞瑧鍘撻梺鍛婄箓鐎氼剟寮抽悙鐑樺€垫慨姗嗗幖閸濇椽鏌＄仦鍓ф创妤犵偞锚椤啰鎷犻煫顓烆棜闂傚倷绀侀幖顐ゆ偖椤愶箑纾规繝闈涱儏缁犳牠鎮峰▎蹇擃仾濠殿垱鎸冲濠氬醇閻旀亽鈧帒霉閻樺眰鍋㈤柟顔筋殘閹叉挳宕熼鍌ゆФ闂備礁鎽滄慨鐢稿礉閺囥埄鏁嬮柕澶嗘櫅缁€瀣亜閺嶃劍鐨戞い锔芥緲椤啴濡堕崱妯烘殫闂佸摜濮撮柊锝夊春閳ь剚銇勯幒鎴濃偓鍛婄瑜忕槐鎺撴綇閵娿儲璇炲Δ鐘靛仦閸ㄥ潡鐛崶顒夋晣闁绘﹩鍠掗崑鎾寸節閸ャ劉鎷?..");
                
                // 濠电姷鏁告慨鐑姐€傞挊澹╋綁宕ㄩ弶鎴狅紱闂侀€炲苯澧撮柡灞剧〒閳ь剨缍嗛崑鍛暦瀹€鍕厸鐎光偓鐎ｎ剛锛熸繛瀵稿婵″洭骞忛悩璇茬闁圭儤鍩堝娑㈡⒒閸屾瑦绁板鐟扮墕閻ｇ兘鎮界粙璺ㄧ崶闂佸搫璇為崨顔筋啎婵犳鍠楅敃鈺呭礂濡綍锝夊醇閻斿墎绠氬銈嗙墬缁诲倹绂嶉悷閭︾唵?Stream 闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁嶉崟顐㈢亰閻庡厜鍋撻柛鏇ㄥ亜閻濇ê顪冮妶鍡楃瑨闁稿﹤顭烽幆宀勫箻閹颁焦瀵岄柣搴秵娴滄粓顢楅姀銈嗗€垫慨妯哄暱閸氬綊鏌ｉ妷顔婚偗妞ゃ垺锕㈤幃娆撳级閹寸偟褰洪梻鍌欒兌椤牓顢栭崱娑樼闁搞儜鍛闂侀潧艌閺呪晠寮鍡欑瘈濠电姴鍊归崳浠嬫煕?
                boolean initialized = initStreamAndConsumerGroup();
                if (initialized && running) {
                    // 闂傚倸鍊搁崐鐑芥嚄閸洍鈧箓宕奸姀鈥冲簥闂佽澹嗘晶妤呭磻鐎ｎ喗鐓曢柍鈺佸暟閳洟鏌涙惔锛勑ч柡灞剧洴楠炴ê螖閳ь剛鈧凹鍓熼幃鍨鐎涙ǚ鎷洪梺鍛婄箓鐎氼厼顔忓┑瀣厱閹兼番鍨规慨鍥础闁秵鈷戞い鎺嗗亾缂佸鏁婚幃锟犳偄閸忚偐鍘介梺褰掑亰閸撴瑧鐥閵囧嫰濡烽敂鐐櫘缂備浇椴哥敮鎺曠亙闂侀€炲苯澧寸€规洘鍔欓獮鏍ㄦ媴閸濄儱骞掗梺鐟板悑閻ｎ亪宕濆畝鍕€剁€规洖娲犻崑鎾舵喆閸曨剛顦ュ┑鐐茬湴閸旀垿寮鍛斀閻庯綆鍋嗛崢浠嬫⒑闂堟稓绠氶柡鍛洴閹﹢鏁撻悩宕囧幍濡炪倖姊婚崢褔鍩€椤掆偓濞尖€崇暦濞差亜鐒垫い鎺嶉檷娴滄粓鏌熸潏鍓хɑ妞ゃ儱顦湁婵犲﹤鐗忛悾鐑樻叏婵犲啯銇濈€规洏鍔嶇换婵嬪磼濠娾偓濡楁挻绻濈喊澶岀？闁稿濮甸幈銊╁Χ閸モ晝鐒块梺鍦劋椤ㄥ懐绮诲☉銏＄厽婵°倐鍋撻柣妤€妫欑粋鎺楁偂鎼存ɑ鏂€闂佺粯鍔曞鍫曀夐悙鐑樼厱闁靛鍎抽崺锝夋煙?pending-list闂傚倸鍊搁崐鐑芥倿閿旈敮鍋撶粭娑樻噽閻瑩鏌熸潏楣冩闁搞倖鍔栭妵鍕冀椤愵澀绮堕梺姹囧€ら崳锝夊蓟瀹ュ牜妾ㄩ梺鍛婃尰閻╊垶宕洪埀顒併亜閹哄秶璐伴柛鐔风箻閺屾盯鎮╅崘鍙夎癁閻庤娲橀崹鍧楃嵁濮椻偓瀵剟濡烽敂鑺ユ緫濠碉紕鍋戦崐鏍ь潖婵犳艾鐓曢柛顐犲劚绾惧潡鏌熼柇锕€鏋ょ痪鍓у帶椤潡鎳滈棃娑樞曞┑鈽嗗亝閸ㄥ潡寮婚悢椋庢殝闁绘鐗愮涵鈧梻浣烘嚀瀵爼骞愰崘鑼殾闁绘梻鈷堥弫鍡涙煕鐏炴崘澹樼紒妤€鑻埞鎴︽偐閸偅姣勯梺绋款儑閸嬨倕鐣疯ぐ鎺撳仺闁告稑锕ゆ禍杈ㄧ節閻㈤潧孝闁哥噥鍋婇、?
                    try {
                        processPendingList(FLASH_COURSE_ORDER_STREAM);
                    } catch (Exception e) {
                        log.warn("闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁撻悩鑼槱閻熸粎澧楃敮鎺楀垂閸岀偞鐓熸俊銈傚亾闁绘锕畷锝堢疀濞戞瑧鍘撻梺鍛婄箓鐎氼參宕抽崷顓犵＜妞ゆ劑鍨绘晥闂佽鍠涢～澶婎焽椤忓牆绠€光偓婵犲倸韦濠电姷顣介崜婵嬫偂閳╁啰顩查柛顐ｆ礀閽?pending-list 婵犵數濮烽弫鍛婃叏娴兼潙鍨傛繛宸簻绾惧潡鏌ゅù瀣珔闁搞劍绻堥弻娑㈠箻濡も偓鐎氼剟寮? {}", e.getMessage());
                    }
                    // 闂傚倸鍊峰ù鍥敋瑜忛幑銏ゅ箛椤旇棄搴婇梺鐟邦嚟婵潧鐣烽弻銉︾厱闁斥晛鍟伴埊鏇㈡煕鎼粹槄鏀婚柕鍥у瀵粙顢曢～顓犳崟缂傚倷鑳舵慨鍨箾婵犲洤钃熼柡鍥╁枔閻濊埖銇勯弽銊や孩閻庢矮鍗抽弻鐔碱敊閼姐倗鐛㈠┑顔硷龚濞咃絿鍒掑▎鎴炲磯闁靛ě灞芥櫏濠电姷鏁搁崑娑⑺囨导瀛樺剮妞ゆ牜鍋涚粻鏍旈敐鍛殲闁稿鍔栫换娑㈠级閹搭厼鍓卞銈庡亜缁夌懓顫忓ú顏勭闁圭粯甯婃竟鏇犵磽娴ｈ棄绱︾紒顔界懇楠炲啫螖閸滀焦鏅ｉ梺闈涢獜缁辨洟宕㈡ィ鍐┾拺闁告繂瀚峰Σ褰掓倵缁楁稑娲ら崥褰掓煕閵夘喚浜圭憸鐗堝笚閸嬫劙鏌涢幇顓炵祷妞ゎ偅甯″铏规嫚閳ヨ櫕鐏嶉梺绋垮婵炲﹪宕洪姀鈩冨劅闁靛鍎抽娲⒑缂佹ê濮囬柣蹇旇壘閳?pending闂傚倸鍊搁崐鐑芥倿閿旈敮鍋撶粭娑樻噽閻瑩鏌熸潏楣冩闁稿顑呴埞鎴︽偐閸欏娅ｉ梺鍝勬閸嬨倕顫忕紒妯诲闁告縿鍎虫婵＄偑鍊戦崕鏌ュ箲閸パ呮殾闁绘鐗婇崕鐔兼煏婵犲偆鍎忔繛灞傚姂楠炴垿宕熼姣尖晠鏌曡箛鏇炐″瑙勬礋濮婃椽妫冮埡浣烘В闂佸憡锚閸氬绮嬮幒妤€绠抽柡鍐ㄥ€婚敍?闂傚倷娴囬褏鈧稈鏅犻、娆撳冀椤撶偟鐛ラ梺鍝勭▉閸樿偐澹曡ぐ鎺撶厵闂傚倸顕崝宥夋煕鐎ｎ亶妯€闁哄本鐩、鏇㈡晲閸℃瑯妲伴梻浣虹帛鐢帡鈥﹂悜钘夎摕鐎广儱鐗滃銊╂⒑閸涘﹥灏甸柛鐘查叄閹儳鐣￠幍铏€婚梺鍦亾濞兼瑩鍩€椤掑倻甯涘ǎ鍥э躬椤㈡稑顭ㄩ崟顐ｇ暚闂備焦鎮堕崝宥囨崲閸愵亝宕叉繝闈涱儏椤懘鏌ㄥ┑鍡橆棤闁靛棙鍔楃槐鎾存媴閸撴彃鍓伴柣搴㈠嚬閸犳牕宓?
                    try {
                        int claimed = claimStalePendingFromOtherConsumers(FLASH_COURSE_ORDER_STREAM, CLAIM_MIN_IDLE, 64);
                        if (claimed > 0) {
                            log.info("Startup claimed pending messages: {}", claimed);
                            processPendingList(FLASH_COURSE_ORDER_STREAM);
                        }
                    } catch (Exception e) {
                        log.warn("闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁撻悩鑼槱閻熸粎澧楃敮鎺楀垂閸岀偞鐓熸俊銈傚亾闁绘锕畷锝堢疀濞戞瑧鍘撻梺鍛婄箓鐎氼參宕抽崷顓犵＜?XCLAIM 婵犵數濮烽弫鍛婃叏娴兼潙鍨傛繛宸簻绾惧潡鏌ゅù瀣珔闁搞劍绻堥弻娑㈠箻濡も偓鐎氼剟寮? {}", e.getMessage());
                    }
                    FLASH_COURSE_ORDER_EXECUTOR.submit(new CourseOrderHandle());
                } else {
                    log.error("Redis Stream init failed, consumer not started");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.info("Course order startup thread interrupted");
            }
        }, "course-order-startup");
        t.setDaemon(true);
        orderStartupThread = t;
        t.start();
    }

    @PreDestroy
    public void destroy() {
        running = false;
        Thread t = orderStartupThread;
        if (t != null) {
            t.interrupt();
        }
        FLASH_COURSE_ORDER_EXECUTOR.shutdownNow();
    }
    
    /**
     * 闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁嶉崟顒佹濠德板€曢崯顖氱暦閺屻儲鐓曠€光偓閳ь剟宕曢幋鐘电闁哄稁鍘介悡娆撴煟濡も偓閻楀﹦娆㈤懠顒傜＜闁?Redis Stream 闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁嶉崟顐㈢亰閻庡厜鍋撻柛鏇ㄥ亜閻濇ê顪冮妶鍡楃瑨闁稿﹤顭烽幆宀勫箻閹颁焦瀵岄柣搴秵娴滄粓顢楅姀銈嗗€垫慨妯哄暱閸氬綊鏌ｉ妷顔婚偗妞ゃ垺锕㈤幃娆撳级閹寸偟褰洪梻鍌欒兌椤牓顢栭崱娑樼闁搞儜鍛闂侀潧艌閺呪晠寮鍡欑瘈濠电姴鍊归崳浠嬫煕?
     * @return 闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢妶鍌氫壕婵ê宕崢瀵糕偓瑙勬礉椤鈧潧銈稿鍫曞箣閻樺灚姣庢繝鐢靛仦閹稿宕洪崘顔肩；闁规儳鐏堥崑鎾舵喆閸曨剛顦ㄩ梺鐓庣秺缁犳牠宕洪悙鍝勭闁挎洍鍋撴鐐灲閺屽秹宕崟顐熷亾閼姐倗鐭欓柛鏇ㄥ灡閳锋帒霉閿濆懏鍟為柛鐔哄仱閺岋絽螖娓氬洦鐤侀梺璇″暙閸忕偓妫冨畷銊╊敇閻愮鍋撻鐐╂斀妞ゆ梻鐡旈悞鐐箾婢跺銆掔紒?     */
        private boolean initStreamAndConsumerGroup() {
        String streamKey = FLASH_COURSE_ORDER_STREAM;
        String groupName = ORDER_CONSUMER_GROUP;

        for (int i = 0; i < 3; i++) {
            if (!running || Thread.currentThread().isInterrupted()) {
                return false;
            }
            try {
                if (!Boolean.TRUE.equals(stringRedisTemplate.hasKey(streamKey))) {
                    RecordId recordId = stringRedisTemplate.opsForStream()
                            .add(streamKey, Collections.singletonMap("init", "true"));
                    if (recordId != null) {
                        stringRedisTemplate.opsForStream().delete(streamKey, recordId);
                    }
                }

                try {
                    stringRedisTemplate.opsForStream().createGroup(streamKey, ReadOffset.from("0"), groupName);
                    log.info("Created Redis Stream consumer group: {}:{}", streamKey, groupName);
                } catch (Exception e) {
                    if (isShutdownException(e)) {
                        break;
                    }
                    String msg = e.getMessage();
                    if (msg != null && msg.contains("BUSYGROUP")) {
                        log.info("Redis Stream consumer group already exists: {}:{}", streamKey, groupName);
                    } else {
                        throw e;
                    }
                }
                return true;
            } catch (Exception e) {
                if (isShutdownException(e)) {
                    return false;
                }
                log.error("Failed to initialize Redis Stream consumer group ({}/3): {}", i + 1, e.getMessage());
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    log.info("Course order startup thread interrupted");
                }
            }
        }
        return false;
    }
    private class CourseOrderHandle implements Runnable {
        String queueName = FLASH_COURSE_ORDER_STREAM;

        @Override
        public void run() {
            int errorCount = 0;
            long lastClaimAt = 0L;
            while (running && !Thread.currentThread().isInterrupted()) {
                try {
                    long nowMillis = System.currentTimeMillis();
                    if (nowMillis - lastClaimAt >= CLAIM_SCAN_INTERVAL_MS) {
                        lastClaimAt = nowMillis;
                        try {
                            int claimed = claimStalePendingFromOtherConsumers(queueName, CLAIM_MIN_IDLE, 32);
                            if (claimed > 0) {
                                log.info("Claimed pending messages: {}", claimed);
                                processPendingList(queueName);
                            }
                        } catch (Exception e) {
                            log.debug("Failed to claim stale pending messages: {}", e.getMessage());
                        }
                    }

                    List<MapRecord<String, Object, Object>> list = stringRedisTemplate.opsForStream().read(
                            Consumer.from(ORDER_CONSUMER_GROUP, ORDER_CONSUMER_NAME),
                            StreamReadOptions.empty().count(1).block(Duration.ofSeconds(2)),
                            StreamOffset.create(queueName, ReadOffset.lastConsumed())
                    );
                    errorCount = 0;
                    if (list == null || list.isEmpty()) {
                        continue;
                    }

                    MapRecord<String, Object, Object> record = list.stream().findFirst().orElse(null);
                    if (record == null) {
                        continue;
                    }
                    Map<Object, Object> values = record.getValue();
                    CourseOrder courseOrder = BeanUtil.fillBeanWithMap(values, new CourseOrder(), true);
                    handleCourseOrder(courseOrder);
                    stringRedisTemplate.opsForStream().acknowledge(queueName, ORDER_CONSUMER_GROUP, record.getId());
                } catch (Exception e) {
                    errorCount++;
                    if (isShutdownException(e)) {
                        log.info("Redis order consumer is shutting down after repeated errors ({})", errorCount);
                        break;
                    }
                    if (errorCount > 10) {
                        log.error("Consumer paused for 30 seconds after repeated errors");
                        try {
                            Thread.sleep(30000);
                            errorCount = 0;
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            log.info("Course order consumer interrupted during backoff");
                        }
                    } else {
                        log.error("Error while consuming order stream (attempt {}), retrying with pending list", errorCount, e);
                        processPendingList(queueName);
                    }
                }
            }
            log.info("Course order consumer exited");
        }
    }

    /**
     * 闂傚倸鍊搁崐宄懊归崶顒婄稏濠㈣泛顑囬々鎻捗归悩宸剰缁炬儳娼￠弻鐔煎礈娴ｇ儤鎲橀梺杞扮濞差參寮婚悢鍏尖拻閻庨潧澹婂Σ顔剧磽娴ｆ彃浜鹃梺绋跨灱閸嬬偤宕戦敐鍛傛棃鏁傞挊澶樺殝濡炪倕绻掓繛鈧柡宀嬬節瀹曞崬螖鐎ｎ偅鏆扮紓鍌欒兌缁垶鎯勯鐐靛祦閻庯綆浜栭弨浠嬫煕椤愶絿濡囬柛娆嶅灲濮婄粯鎷呯憴鍕哗闂佸憡鏌ㄩ惌鍌氱暦閹版澘閿ゆ俊銈傚亾缂佺姷濞€閺岀喖骞戦幇闈涙閻庣懓鎲＄换鍐Φ閸曨垰鍐€闁靛ě浣插亾閹烘鐓?pending-list 濠电姷鏁告慨鐑藉极閹间礁纾婚柣鎰惈閸ㄥ倿鏌ｉ姀鐘冲暈闁稿顑呴埞鎴︽偐閹绘帗娈銈嗘礋娴滃爼寮诲☉妯锋婵☆垰鍚嬮幉濂告⒑閸濆嫭濯奸柛鎾跺枛瀵鈽夐姀鈩冩珕缂傚倷闄嶉崹铏圭矉閸嶅牽IM闂傚倸鍊搁崐鐑芥倿閿旈敮鍋撶粭娑樻噽閻瑩鏌熷▎鈥崇湴閸旀垿宕洪埀顒併亜閹烘垵鈧崵澹曟總绋跨骇闁割偅绋戞俊璺ㄧ磼閻樿秮顏堟箒濠电姴锕ょ€氼參宕愰幇顔瑰亾鐟欏嫭绀€鐎规洦鍓濋悘鎺楁⒑閸涘﹦绠撻悗姘噹椤繈鎳滈悽闈涘箺?minIdle 闂傚倸鍊搁崐鐑芥倿閿曞倹鍎戠憸鐗堝笒缁€澶屸偓鍏夊亾闁逞屽墴閸┾偓妞ゆ帊绀侀崵顒勬煕濡搫鈷旈柛鎺撳浮瀵噣宕奸悢灏佸亾婵犳碍鐓㈡俊顖欒濡叉椽鏌ｉ敐鍛毐妞ゎ亜鍟存俊鍫曞幢濞嗗浚娼风紓鍌欐祰椤曆囧疮閹殿喖鍨濆┑鐘叉祩閺佸鏌嶈閸撶喎顕ｇ拠娴嬫闁靛繒濮烽濠囨⒑鐟欏嫬鍔ゆい鏇ㄥ弮瀹曟瑩鏁嶉崟顓狅紳闂佺鏈銊ョ摥婵＄偑鍊栭崹鐢杆囬鐐村仼鐎瑰嫰鍋婇悡銉╂煕閹邦厼鍔ら柟顔藉灴濮婅櫣鍖栭弴鐐测拤濡炪倕绻掗崗妯讳繆閻戣棄鐓涢柛灞剧煯閸栨牠姊绘担鍝ョШ闁稿锕畷鎶筋敋閳ь剙顕ｉ妸锕€顕遍悗娑欘焽閸樻捇鎮峰鍕煉鐎规洘绮岄埢搴ㄥ箻瀹曞洨鏋冮梺鐟板悑閻ｎ亪宕濆畝鈧划濠氬冀椤撶喓鍘搁梺鎼炲劗閺呮盯寮搁弮鍫熺厓缂備焦蓱椤ュ牓鏌熼绛嬫疁闁轰焦鍔欏畷姗€濡搁妷搴涘姂濮?     * 闂傚倸鍊风粈渚€骞栭位鍥敃閿曗偓閻ょ偓绻濇繝鍌滃闁藉啰鍠栭弻鏇熺箾閸喖澹勫┑鐐叉▕娴滄粓宕橀埀顒€顪冮妶鍡樺暗闁稿鐩幃闈浳熸笟顖涘瘜闂侀潧鐗嗗Λ妤冪箔閸屾粎纾奸悹浣告贡缁♀偓閻庤娲橀崹濂杆囪ぐ鎺撶厸鐎光偓閳ь剟宕伴幘璇茬劦妞ゆ帊鑳堕埊鏇㈡煥濮橆兘鏀芥い鏂垮悑閹兼劙鏌?claim 闂傚倸鍊搁崐鐑芥倿閿曞倹鍎戠憸鐗堝笒缁€澶屸偓鍏夊亾闁逞屽墴閸┾偓妞ゆ帊绀侀崵顒勬煕濡搫鈷旈柛鎺撳浮瀵噣宕奸悢灏佸亾婵犳碍鐓㈡俊顖欒濡叉椽鏌ｉ敐鍛毐妞ゎ亜鍟存俊鍫曞幢濞嗗浚娼风紓鍌欑椤戝棛鏁敓鐘茬闊洦娲嶉崑鎾绘晲鎼粹剝鐏嶉梺缁樻尰缁嬫垿婀侀梺鎸庣箓閻楀﹪藟婢舵劖鐓熼柟鍝勭Ф閻瑩鏌?     */
    private int claimStalePendingFromOtherConsumers(String streamKey, Duration minIdle, int maxIds) {
        StreamInfo.XInfoConsumers consumers = stringRedisTemplate.opsForStream().consumers(streamKey, ORDER_CONSUMER_GROUP);
        if (consumers == null || consumers.isEmpty()) {
            return 0;
        }

        int totalClaimed = 0;
        for (int i = 0; i < consumers.size(); i++) {
            StreamInfo.XInfoConsumer consumer = consumers.get(i);
            if (consumer == null) {
                continue;
            }
            String consumerName = consumer.consumerName();
            if (consumerName == null || ORDER_CONSUMER_NAME.equals(consumerName)) {
                continue;
            }
            Long pendingCount = consumer.pendingCount();
            if (pendingCount == null || pendingCount <= 0) {
                continue;
            }

            PendingMessages pendingMessages = stringRedisTemplate.execute((RedisCallback<PendingMessages>) connection ->
                    connection.streamCommands().xPending(
                            streamKey.getBytes(),
                            ORDER_CONSUMER_GROUP,
                            RedisStreamCommands.XPendingOptions
                                    .range(Range.unbounded(), (long) Math.min(maxIds, pendingCount.intValue()))
                                    .consumer(consumerName)
                    )
            );
            if (pendingMessages == null || pendingMessages.isEmpty()) {
                continue;
            }

            List<RecordId> ids = new java.util.ArrayList<>();
            for (PendingMessage pm : pendingMessages) {
                if (pm == null) {
                    continue;
                }
                if (pm.getElapsedTimeSinceLastDelivery() != null
                        && pm.getElapsedTimeSinceLastDelivery().compareTo(minIdle) >= 0) {
                    ids.add(pm.getId());
                    if (ids.size() >= maxIds) {
                        break;
                    }
                }
            }
            if (ids.isEmpty()) {
                continue;
            }

            List<ByteRecord> claimedRecords = stringRedisTemplate.execute((RedisCallback<List<ByteRecord>>) connection ->
                    connection.streamCommands().xClaim(
                            streamKey.getBytes(),
                            ORDER_CONSUMER_GROUP,
                            ORDER_CONSUMER_NAME,
                            RedisStreamCommands.XClaimOptions.minIdle(minIdle).ids(ids.toArray(new RecordId[0]))
                    )
            );

            if (claimedRecords == null || claimedRecords.isEmpty()) {
                continue;
            }
            totalClaimed += claimedRecords.size();
        }
        return totalClaimed;
    }

    /**
     * 婵犵數濮烽弫鍛婃叏娴兼潙鍨傞柣鎾崇岸閺嬫牗绻涢幋鐐茬劰闁稿鎸搁～婵嬫偂鎼淬垻褰庢俊銈囧Х閸嬫盯宕婊勫床婵犻潧顑呭婵囥亜閹般劌澧查柣顐㈢箻濮婄粯鎷呯粵瀣秷闂佺瀛╂繛濠傜暦椤栫偛閿ゆ俊鐐存⒒閸忔ê鐣烽妸鈺婃晩闁告挆灞芥櫗闂傚倷鑳堕幊鎾绘偤閵娧勫床闁告洦鍓氬▍鐘绘煥濠靛棭妲归柣鎾存礋閺屾洘绻涢崹顔煎闂侀€炲苯澧繛纭风節閻涱喗绻濋崶褏顔掗柣鐘叉处瑜板啰绮ｅ☉姗嗘富闁靛牆妫欑亸鐢告煕閻樻煡鍙勯柛鈹惧亾濡炪倖甯婄粈渚€鍩㈤弴銏＄厵妞ゆ梻鐡斿▓婊堟煙椤旇崵鐭欑€规洖缍婇、鏇㈠閿涘嫭娈紓鍌氬€搁崐鐑芥⒔瀹ュ绀夌€广儱顦伴崑鍌炴煥閻斿搫孝缂?pending-list 濠电姷鏁告慨鐑藉极閹间礁纾婚柣鎰惈閸ㄥ倿鏌ｉ姀鐘冲暈闁稿顑呴埞鎴︽偐閹绘帗娈銈嗘礋娴滃爼寮诲☉妯锋婵炲棙鍔楃粙鍥级?     * 闂傚倸鍊峰ù鍥х暦閸偅鍙忛柡澶嬪殮濞差亜围濠㈣泛顑呮禒閬嶆⒑闂堟侗鐒鹃柛搴㈢懇閺佹劖寰勬繝鍕靛悈闂備焦瀵уΛ浣规叏閵堝應鏋嶉柡宓偓閺€鑺ャ亜閺冨倹娅曠紒鐘虫崌閺屾洟宕奸姀鈺佹is Stream 闂?pending 闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢妶鍌氫壕婵ê宕崢瀵糕偓瑙勬礀缂嶅﹪銆侀弮鍫濋唶婵犻潧鐗嗘慨锔戒繆閻愵亜鈧牜鏁繝鍥ㄥ殑闁割偅娲橀崕妤呮倵閿濆骸鏋熼柛濠勬暬閺屾盯鈥﹂幋婵呯敖闂佹椿鍘奸敃顏堝蓟瀹ュ瀵犲鑸瞪戦埢鍫ユ倵鐟欏嫭绀€闁靛牊鎮傚顐﹀箛閺夊灝绐涘銈嗙墬椤ㄥ懏绂嶉悙顑句簻闁规儳宕悘顏堟煟閹捐泛鈻堥柡灞稿墲瀵板嫮鈧綆浜堕崵瀣⒑闂堚晝绉┑顔哄€楅幑銏犫槈閵忊剝娅滈柟鑲╄ˉ閸撴繈鎮樺澶嬧拺閻犲洠鈧磭浠┑鈽嗗亜閸熸潙顕ｉ锕€纾奸柣鎰皺椤ρ勭節閵忥絾纭鹃柨鏇稻缁旂喖寮撮悙鈺傛杸闂佺粯顭囩划顖氣槈瑜庣换娑氫沪閸屾埃鍋撳┑瀣畾濞撴埃鍋撴い銏＄洴閹瑩寮堕幋婊冨闂佽崵鍠愮划宥呂涢崘顓燂紓闂備礁婀遍崑鎾诲几婵傜鍑犻柡鍐ㄧ墛閻撴瑩寮堕崼銉х暫婵＄虎鍣ｉ弻锟犲椽娴ｇ顫紓浣虹帛閻╊垶鐛€ｎ喗鍊婚柛鈩冾焽閺嗩垳绱撻崒娆掝唹闁稿鎹囬幃妤呮晲鎼存ê浜鹃柕蹇嬪灪閸も偓濡炪値鍘归崝鎴濈暦濮椻偓閸┾剝绻濋崘璺ㄧ＜闂傚倸鍊峰ù鍥ь浖閵娧勵偨闁跨喓濮撮梻顖炴煥濠靛棭妲虹€规挷绶氶弻鐔兼焽閿曗偓楠炴﹢鏌ｉ悢椋庣Ш闁哄苯绉烽¨渚€鏌涢幘璺烘瀻闁伙絿鍏橀獮搴ㄦ寠婢跺矈鍟囧┑鐐舵彧缁查箖鎮洪弴鈽嗘澓婵犵绱曢崑鎴﹀磹閺嶎厽鍋嬫俊銈呭暟閻瑩鏌熼悧鍫熺凡缂佲偓閸℃稒鐓欓柣鎴灻悞楣冩煟閺傛寧顥㈤柟顔款潐閵堬箓骞愭惔顔诲摋闂備礁鐤囬褔鎯夐懖鈺傤潟闁圭儤鎸荤紞鍥煏婵炑冩噽閺嗩偅绻濋悽闈涗哗濠㈢懓鐗撻、姘愁樄闁糕斂鍨洪幆鏃堝Ω閵壯屽晪闂備焦鍎冲ù姘跺磻閹烘挾顩烽柨鏇楀亾闁宠鍨块幃婊堝炊閳轰礁鐓傛繝鐢靛仩椤曟粍淇婇崶顒€绠查柕蹇嬪€曠粈鍐┿亜韫囧海顦﹀ù婊堢畺閺屾盯鈥﹂幋婵呯凹闂佺粯鎸堕崕鐢稿蓟瀹ュ瀵犲鑸瞪戦埢鍫ユ倵鐟欏嫭绀€闁靛牊鎮傚顐﹀箛閺夊灝绐涘銈嗙墬椤ㄥ懏绂嶉悙顑句簻闁规儳宕悘顏堟煟閹捐泛鈻堥柡灞稿墲瀵板嫮鈧綆浜堕崵瀣⒑闂堚晝鍒扮紓宥咃躬瀵鎮㈢喊杈ㄦ櫓闂佸吋浜介崕鎶剿囨导瀛樺€甸悷娆忓缁€鈧梺缁樼墱閸樠囨偩閻戠瓔鏁冮柨鏇楀亾缂佲偓鐎ｎ偁浜滈柟鎹愭硾閺嬫垿鏌ｉ敂鎯т槐婵?     */
    private void processPendingList(String queueName) {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                List<MapRecord<String, Object, Object>> list = stringRedisTemplate.opsForStream().read(
                        Consumer.from(ORDER_CONSUMER_GROUP, ORDER_CONSUMER_NAME),
                        StreamReadOptions.empty().count(1),
                        StreamOffset.create(queueName, ReadOffset.from("0"))
                );
                if (list == null || list.isEmpty()) {
                    break;
                }

                MapRecord<String, Object, Object> record = list.stream().findFirst().orElse(null);
                if (record == null) {
                    break;
                }
                Map<Object, Object> values = record.getValue();
                CourseOrder courseOrder = BeanUtil.fillBeanWithMap(values, new CourseOrder(), true);
                handleCourseOrder(courseOrder);
                stringRedisTemplate.opsForStream().acknowledge(queueName, ORDER_CONSUMER_GROUP, record.getId());
            } catch (Exception e) {
                if (isShutdownException(e)) {
                    break;
                }
                log.error("Error while processing pending list", e);
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    log.info("Course order pending-list handler interrupted");
                }
            }
        }
    }

    private boolean isShutdownException(Exception e) {
        Throwable current = e;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && (message.contains("destroyed")
                    || message.contains("Connection closed")
                    || message.contains("executor not accepting a task"))) {
                return true;
            }
            current = current.getCause();
        }
        return Thread.currentThread().isInterrupted();
    }

    private void handleCourseOrder(CourseOrder courseOrder) {
        // 闂傚倸鍊搁崐椋庣矆娓氣偓瀹曘儳鈧綆鍠栫壕鍧楁煙閹増顥夐幖鏉戯躬閺屻倝鎳濋幍顔肩墯婵炲瓨绮岀紞濠囧蓟濞戙垹唯妞ゆ梻鍘ч～顏堟⒑缁嬫鍎嶉柛鏃€鍨垮濠氬即閻旇櫣鐦堥棅顐㈡处濞叉粓寮抽悩缁樷拺?
        Long userId = courseOrder.getUserId();
        RLock lock = redissonClient.getLock("lock:course:order:" + userId);
        boolean isLock = lock.tryLock();
        if (!isLock) {
            log.error("Duplicate flash order is not allowed");
            return;
        }

        try {
            proxy.createCourseOrder(courseOrder);
        } finally {
            lock.unlock();
        }
    }

    private ICourseOrderService proxy;

    @Override
    public Result flashCourse(Long courseId) {
        // 闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢妶鍥╃厯闂佸憡娲﹂崢钘夌暦閸欏绡€闂傚牊渚楅崕鎰版煕鐎ｎ倖鎴犳崲濞戙垹骞㈡俊銈呭暢缁屽潡姊洪幆褏绠烘い顐㈩槺閳ь剚纰嶅畝鎼佸蓟閻旇櫣纾兼俊顖涙そ閸炶泛鈹戞幊閸婃洟骞婅箛娑欏亗婵炴垯鍨洪悡鏇熴亜閹板墎鎮肩紒鐘劜娣囧﹪骞撻幒鏃傂ㄩ梺鍝勭焿缁绘繂鐣烽妸鈺婃晝闁靛繒濮磋闂佽瀛╅鏍窗濮樿泛鏋佸┑鐘宠壘缁犳牠鏌曢崼婵愭Ц缁炬儳鍚嬬换婵囩節閸屾稑顎涘┑鈩冪叀娴滆泛顫忕紒妯诲闁告繂瀚禒姗€姊虹€癸附婢樻俊鍧楁煕閻樿宸ユい鎾炽偢瀹曨亪宕橀娑樹壕闁割煈鍟旇ぐ鎺撳亗閹艰揪绲鹃幉濂告⒑缂佹ɑ灏柛濠傛健楠炲啫顫滈埀顒勫箖濞嗘挻鍤嬫繛鍫熷椤ュ绻濋悽闈涗沪闁搞値浜畷鍫曞Ω瑜嶉獮鍫ユ⒑鐠囨彃鍤辩紓宥呮瀹曟垶寰勭€ｎ剛褰惧┑鈽嗗灥閸嬫劗澹曟總鍛婄厪濠电偛鐏濇俊娲煕濮樼厧浜伴柡?婵犵數濮烽弫鎼佸磻閻愬搫鍨傞柛顐ｆ礀缁犱即鏌熺紒銏犳灈缁炬儳顭烽弻鐔煎箲閹邦啩婊堟煟閻旂厧浜伴柣鎾卞劦閺屾盯鍩勯崗锔界矒閸┾偓妞ゆ巻鍋撻柛鐔稿濡叉劙骞掑Δ鈧猾宥夋煃瑜滈崜鐔肩嵁閹版澘绀冮柤纰卞墯濞堥箖姊虹捄銊ユ灁濠殿喗鎸冲畷锟犲箮閼恒儳鍘介梺鍝勫€圭€笛囧箚閸儲鐓冩い蹇撴椤ｇ厧菐閸パ嶈含濠碘€崇埣瀹曞爼鈥栭鍝勭伈闁哄矉缍侀、姗€鎮滈崱妯炪劌鈹?
        com.skillshare.entity.FlashCourse flashCourse = flashCourseService.getById(courseId);
        if (flashCourse == null) {
            return Result.fail("FLASH_COURSE_NOT_FOUND");
        }
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        if (flashCourse.getBeginTime() != null && flashCourse.getBeginTime().isAfter(now)) {
            return Result.fail("FLASH_NOT_STARTED");
        }
        if (flashCourse.getEndTime() != null && flashCourse.getEndTime().isBefore(now)) {
            return Result.fail("FLASH_ENDED");
        }

        // 闂傚倸鍊搁崐椋庣矆娓氣偓瀹曘儳鈧綆鍠栫壕鍧楁煙閹増顥夐幖鏉戯躬閺屻倝鎳濋幍顔肩墯婵炲瓨绮岀紞濠囧蓟濞戙垹唯妞ゆ梻鍘ч～顏堟⒑缁嬫鍎嶉柛鏃€鍨垮濠氬即閻旇櫣鐦堥棅顐㈡处濞叉粓寮抽悩缁樷拺缂備焦蓱鐏忕増淇婇悙鑼憙
        Long userId = UserHolder.getUser().getId();
        // 闂傚倸鍊峰ù鍥х暦閸偅鍙忛柟鎯板Г閳锋梻鈧箍鍎遍ˇ顖炲垂閸岀偞鐓熼柣鏃傤焾椤ュ鏌￠崱顓犵暤闁哄矉缍侀獮鎺楀箻閸撲礁骞?
        long orderId = redisIdWorker.nextId("course:order");
        // 闂傚倸鍊搁崐椋庣矆娴ｉ潻鑰块梺顒€绉甸崑锟犳煙閹増顥夋鐐灲閺屽秹宕崟顐熷亾瑜版帒绾х紒鏃€螤a闂傚倸鍊搁崐鐑芥嚄閸洖鍌ㄧ憸鏃堝箖濞差亜惟鐟滃秹寮搁崼鈶╁亾楠炲灝鍔氶柟閿嬪灴閹?
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                courseId.toString(), userId.toString(), String.valueOf(orderId)
        );
        int r = result.intValue();
        if (r != 0) {
            // 濠电姷鏁告慨鐑藉极閹间礁纾绘繛鎴炵懃缁剁偤鏌涢妷顔煎缂佲偓閸喓绡€闂傚牊绋掗敍鏃堟煠閺夎法浠㈤棁澶愭煥濠靛棙鎼愰柛鏂款儔閹顫濇潏鈺佺闂侀潧娲ょ€氫即鐛Ο灏栧亾闂堟稒鎲搁柣锝嗘そ閺岋絾鎯旈姀銏╂殹婵犵數鍋涢敃顏堢嵁閸愵亝鍏滈柛婊€鐒︿簺闂備浇顕х€涒晠宕欒ぐ鎺戠煑闁告劦鍠栫粻?
            return Result.fail(r == 1 ? "OUT_OF_STOCK" : "DUPLICATE_ORDER");
        }
        // 闂傚倸鍊搁崐椋庣矆娓氣偓瀹曘儳鈧綆鍠栫壕鍧楁煙閹増顥夐幖鏉戯躬閺屻倝鎳濋幍顔肩墯婵炲瓨绮岀紞濠囧蓟濞戙垹唯妞ゆ梻鍘ч～顏堟⒑閸濆嫭濯奸柛鎾跺枛瀵鈽夐姀鈺傛櫇闂佹寧绻傚ú銊╂偂閸岀偞鈷戞慨鐟版搐婵′粙鏌涢妸銉﹀仴鐎殿喛顕ч埥澶愬閻樻剚妫熼梺鑽ゅ仦缁嬪牓鍩€椤掆偓閸樻牗绔熼弴銏♀拺闁革富鍘剧敮娑㈡偨椤栨侗娈滅€殿喗濞婂鎾閳锯偓閹锋椽姊洪悡搴綗闁稿﹥娲樼粋鎺戭煥閸曨亞绠氬銈嗗姧缂嶅棗鈻撳鍕╀簻闁靛繆鈧啿鎽靛銈冨灪閻熲晠骞冨▎鎿冩晢闁逞屽墴椤㈡岸鏁撻悩鏂ユ嫼闁诲骸婀辨慨鐢杆夋径鎰厵闁惧浚鍋勬慨澶岀磼?
        proxy = (ICourseOrderService) AopContext.currentProxy();

        // 缂傚倸鍊搁崐鎼佸磹閻戣姤鍊块柨鏇炲€搁拑鐔兼煏婵炵偓娅撻柡浣稿閺屾稑鈽夐崡鐐茬闂佸搫妫庨崐婵嬪蓟濞戙垹鐒洪柛鎰典簴濡插牏绱撴担鎻掍壕闂佺硶鍓濋…鍥╃不妤ｅ啯鐓欓悗鐢殿焾閸撻亶鏌ｉ幒鏃€娅曠紒杈ㄥ浮楠炲鈧綆鍠楅宥夋⒑闁稓鈹掗柛鏂跨焸閸╃偤骞嬮敃鈧粻濠氭偣閸濆嫭鎯堥柣鎾冲€荤槐鎾诲磼濞嗘垵濡介梺鍝ュ仩瀹曢潧危閹版澘鍗抽柕蹇曞Х椤斿棝鏌ｆ惔顖滅У闁哥姵鐗犻敐鐐哄川鐎涙鍘藉┑鈽嗗灠閻忔繈鎯冮悜妯镐簻闁挎柨鐏濆畵鍡樻叏婵犲啯銇濇鐐村姈閹棃鏁愰崒娑辨綌闂傚倷鐒﹀鍧楀储婵傜纾归柛锔诲幐閸嬫捇妫冨☉鏍т划闂佺硶鏅换婵嗙暦閵娾晩鏁囬柣娆屽亾婵″樊鍨堕弻锝嗘償閿涘嫮鏆涢梺绋块叄娴滃爼鐛繝鍐╁劅妞ゎ厼锕﹂崗妯虹暦閵娾晩鏁嶆繝濠傛嫅缁辨煡姊绘担鍛婃儓闁哥噥鍨跺畷褰掓偨閸涘﹤鈧爼鏌ㄩ悢鍝勑ｉ柛濠勬暬閺屻劌鈹戦崱妤婁紑缂備焦鍔栧濠氬焵椤掑喚娼愭繛鍙壝悾婵堢矙濞嗘儳娈ㄩ梺鍓插亝濞叉牠宕归崒娑栦簻闁哄倸澧介惌娆撴煛娓氬洣閭慨濠呮閹风娀骞撻幒婵嗗Ψ缂傚倷绀侀鍡欐暜閿熺姴鏋侀悗锝庝簴閺€浠嬫煟濮楀棗浜滃ù婊勫劤椤啴濡堕崨顖滎唶闂佺娅曢崝娆撳Υ?Redis 濠电姷鏁告慨鐑藉极閹间礁纾婚柣鎰惈閸ㄥ倿鏌ｉ姀鐘冲暈闁稿顑呴埞鎴︽偐閹绘帗娈銈嗘礋娴滃爼寮诲☉妯锋闁告鍋為悘鎾绘⒑瀹曞洨甯涙慨濠傜秺婵＄敻宕熼姘鳖啋闁荤姾娅ｅú鍛存晲婢跺鍘介梺鎸庣箓椤︻噣骞夋ィ鍐╃厸閻忕偟鏅晥婵犵绱曢崗姗€寮崒鐐茬鐟滃繘宕㈠鍕箚闁绘劦浜滈埀顑懎绶ゆ繛宸簻閻ょ偓绻濋棃娑卞剰缂佺姷鍠栭弻鐔虹磼閵忕姵鐏堥梻浣稿船濞差參寮婚妸銉㈡斀闁糕剝渚楅埀顒侇殜閺岀喖顢欓崗鐓庢畻濠殿喖锕ュ钘夌暦閵婏妇绡€閹兼番鍨婚弳锔界節閻㈤潧浠︾憸鏉垮暟缁棁銇愰幒鎴炴К闂?
        Course course = courseService.getById(courseId);
        if (course == null) {
            CourseOrder rollbackOrder = new CourseOrder();
            rollbackOrder.setCourseId(courseId);
            rollbackOrder.setUserId(userId);
            rollbackOrder.setOrderType(2);
            restoreStockAndRollbackUserFlag(rollbackOrder);
            return Result.fail("COURSE_NOT_FOUND");
        }

        CourseOrder order = new CourseOrder();
        order.setId(orderId);
        order.setUserId(userId);
        order.setCourseId(courseId);
        order.setOrderType(2);
        order.setStatus(ORDER_STATUS_PENDING_PAYMENT);
        order.setPayAmount(course.getPrice());
        order.setCreateTime(java.time.LocalDateTime.now());
        order.setUpdateTime(java.time.LocalDateTime.now());

        try {
            CourseOrder savedOrder = createFlashCourseOrderSync(order);
            return Result.ok(savedOrder.getId());
        } catch (Exception e) {
            log.error("闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁撻悩鍐叉疄婵°倧绲介崯顖炲磿濡ゅ懏鐓曠€光偓閳ь剟宕戝☉銏″€?闂傚倸鍊搁崐椋庣矆娓氣偓楠炲鏁嶉崟顒佹濠德板€曢崯浼存儗濞嗘挻鐓欓悗鐢殿焾鍟哥紒鎯у綖缁瑩寮婚悢鐓庣鐟滃繒鏁☉銏＄厓闂佸灝顑嗛ˉ鍫ユ煛瀹€鈧崰鏍蓟閸ヮ剚鏅濋柍褜鍓熼悰顔嘉旀担鍏哥盎闁挎粌顭峰畷鍫曞Ω瑜嶉獮妤佺節瀵伴攱婢橀埀顒佹礈閳ь剚鑹鹃崲鏌モ€﹂崶顒€绠涢柣妤€鐗忛崢閬嶆煙閸忓吋鍎楅柛鐘崇墬閺呰埖瀵肩€涙鍘甸悗鐟板閸嬪﹪宕曢弬搴撴斀妞ゆ梻鎳撴禍楣冩⒒娴ｈ櫣甯涙い顓炵墢娴滅鈻庨幘宥呮喘閹囧醇閵忋垻妲囬梻渚€娼х换鍡涘焵椤掆偓閸熸寧鎱ㄩ崫銉х＝濞撴艾娲ら弸娑橆熆瑜岀划娆撶嵁? orderId={}, courseId={}, userId={}", orderId, courseId, userId, e);
            restoreStockAndRollbackUserFlag(order);
            return Result.fail("ORDER_CREATE_FAILED");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result buyCourse(Long courseId) {
        if (courseId == null) {
            return Result.fail("COURSE_ID_REQUIRED");
        }
        Long userId = UserHolder.getUser().getId();

        Course course = courseService.getById(courseId);
        if (course == null) {
            return Result.fail("COURSE_NOT_FOUND");
        }
        if (course.getStatus() != null && course.getStatus() != 1) {
            return Result.fail("COURSE_OFFLINE");
        }
        if (course.getPrice() == null || course.getPrice() <= 0) {
            return Result.fail("INVALID_PRICE");
        }

        int count = query()
                .eq("user_id", userId)
                .eq("course_id", courseId)
                .and(w -> w.isNull("status").or().notIn("status", ORDER_STATUS_CANCELLED, ORDER_STATUS_REFUNDED))
                .count();
        if (count > 0) {
            return Result.fail("DUPLICATE_ORDER");
        }

        long orderId = redisIdWorker.nextId("course:order");
        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        CourseOrder order = new CourseOrder();
        order.setId(orderId);
        order.setUserId(userId);
        order.setCourseId(courseId);
        order.setOrderType(1);
        order.setStatus(ORDER_STATUS_PENDING_PAYMENT);
        order.setPayAmount(course.getPrice());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        save(order);

        return Result.ok(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result payOrder(Long orderId, Integer payType) {
        if (orderId == null) {
            return Result.fail("ORDER_CREATE_FAILED");
        }
        if (payType == null) {
            payType = 1;
        }
        if (payType != 1) {
            return Result.fail("UNSUPPORTED_PAY_TYPE");
        }

        Long userId = UserHolder.getUser().getId();
        RLock lock = redissonClient.getLock("lock:course:order:pay:" + orderId);
        lock.lock();
        try {
            CourseOrder order = getById(orderId);
            if (order == null) {
                return Result.fail("ORDER_NOT_FOUND");
            }
            if (!userId.equals(order.getUserId())) {
                return Result.fail("NO_PERMISSION_TO_PAY");
            }
            if (order.getStatus() != null && order.getStatus() != ORDER_STATUS_PENDING_PAYMENT) {
                if (order.getStatus() == ORDER_STATUS_PAID) {
                    if (order.getCourseId() != null) {
                        userCourseService.grant(userId, order.getCourseId());
                    }
                    return Result.ok(order);
                }
                if (order.getStatus() == ORDER_STATUS_CANCELLED) {
                    return Result.fail("ORDER_CANCELLED_RETRY");
                }
                if (order.getStatus() == ORDER_STATUS_REFUNDED) {
                    return Result.fail("ORDER_REFUNDED_RETRY");
                }
                if (order.getStatus() == ORDER_STATUS_BOOKED) {
                    return Result.fail("ORDER_BOOKED_CANNOT_PAY");
                }
                if (order.getStatus() == ORDER_STATUS_COMPLETED) {
                    return Result.fail("ORDER_COMPLETED_CANNOT_PAY");
                }
                return Result.fail("ORDER_STATUS_INVALID_FOR_PAY");
            }
            if (order.getPayAmount() == null || order.getPayAmount() <= 0) {
                return Result.fail("BALANCE_NOT_ENOUGH");
            }

            // 1) 闂傚倸鍊搁崐椋庣矆娴ｉ潻鑰块梺顒€绉查埀顒€鍊块、娆撳箚瑜忕粵蹇斾繆閵堝繒鍒伴柛鐘冲哺瀵偊宕熼鍌滎啎闂佺硶鍓濊摫閻忓繋鍗抽弻锟犲椽娴ｇ鈷嬮梺鍝勬湰閻╊垶銆侀弴銏℃櫜闁搞儮鏅濋崢鎺旂磽閸屾瑧顦︽い鎴濇噹鐓ら柕鍫濈墢娴滈亶姊绘担铏瑰笡妞ゃ劌鎳橀幃褑绠涢弴鐘辩瑝闂佸搫绋侀崢浠嬫偂濞戞ǜ鈧帒顫濋浣规倷闂佸搫顑囬崰鎾舵閹烘纾兼繛鎴烆焽閻熴劌顪冮妶搴′簼缂侇喗鎸搁悾閿嬬附缁嬫娼婇梺闈涚箚閺呮粌鐡?
            Result deductRes = walletService.deduct(userId, order.getPayAmount(), orderId);
            if (Boolean.FALSE.equals(deductRes.getSuccess())) {
                return deductRes;
            }

            Course course = courseService.getById(order.getCourseId());
            if (course != null && course.getTalentId() != null) {
                com.skillshare.entity.Talent talent = talentService.getById(course.getTalentId());
                if (talent != null && talent.getUserId() != null) {
                    Result incomeRes = walletService.income(talent.getUserId(), order.getPayAmount(), orderId);
                    if (Boolean.FALSE.equals(incomeRes.getSuccess())) {
                        throw new com.skillshare.exception.BusinessException("闂傚倸鍊峰ù鍥敋瑜嶉湁闁绘垼妫勯弸渚€鏌熼梻瀵割槮闁稿被鍔庨幉姝岀疀閺囩偛鐏婂銈嗘尪閸ㄥ綊鎮為崹顐犱簻闁圭儤鍨甸顏堟煟閹惧瓨绀嬮柣鎿冨亰瀹曟儼顧侀柛搴＄箻閺屾盯寮拠鎻掑濡炪値鍙€濞夋洟骞戦崟顖氫紶闁告洖鍚€閻ヮ亪鏌ｆ惔锛勪粵婵犮垺顭囬埀顒佸嚬閸樺ジ鈥﹂崶顏嗙杸婵炴垼椴搁弲婵嬫⒑? " + incomeRes.getErrorMsg());
                    }
                }
            }

            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            order.setPayType(payType);
            order.setPayTime(now);
            order.setStatus(ORDER_STATUS_PAID);
            order.setUpdateTime(now);
            updateById(order);

            if (order.getCourseId() != null) {
                userCourseService.grant(userId, order.getCourseId());
            }

            return Result.ok(order);
        } finally {
            lock.unlock();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result cancelUnpaidOrder(Long orderId) {
        if (orderId == null) {
            return Result.fail("ORDER_CANCEL_FAILED");
        }
        Long userId = UserHolder.getUser().getId();
        RLock lock = redissonClient.getLock("lock:course:order:cancel:" + orderId);
        lock.lock();
        try {
            CourseOrder order = getById(orderId);
            if (order == null) {
                return Result.fail("ORDER_NOT_FOUND_OR_PROCESSING");
            }
            if (!userId.equals(order.getUserId())) {
                return Result.fail("NO_PERMISSION_TO_CANCEL");
            }
            if (order.getStatus() == null || order.getStatus() != ORDER_STATUS_PENDING_PAYMENT) {
                return Result.fail("ORDER_STATUS_INVALID_FOR_CANCEL");
            }

            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            order.setStatus(ORDER_STATUS_CANCELLED);
            order.setUpdateTime(now);
            updateById(order);

            // 闂傚倸鍊搁崐鐑芥倿閿曞倸绠栭柛顐ｆ礀绾惧潡鏌熼幆鐗堫棄缁炬儳顭烽弻锝呂熼悡搴″闂佹寧绋戦崐鍨潖濞差亜鎹舵い鎾跺仜娴犳﹢姊虹€癸附婢樻慨鍌涱殽閻愭潙濮嶆鐐寸墬閹峰懘鎮锋０浣诡潟?+ 闂傚倸鍊搁崐鐑芥倿閿曞倸绠栭柛顐ｆ礀绾惧潡鏌熼幆鐗堫棄缁炬儳顭烽弻锝夊箛閻楀牊閿梺鎼炲妽缁诲牓骞冨Δ鈧埥澶娾枎濡厧濮洪梻浣哥－缁垰螞閸愵喖钃熺€广儱鐗滃銊╂⒑閸涘﹥灏版慨妯稿妿閸掓帞鈧綆浜堕崥瀣煕閳╁厾顏堬綖閿熺姵鈷戦悷娆忓閸熷繘鏌涢敐搴℃灍閻庨潧銈稿畷鍫曨敆娴ｅ弶瀚奸梻浣告啞缁嬫垿鈥﹂鈧埢鎾诲即閻旇櫣顔曢梺鍛婄懃椤р偓闁兼澘娼￠弻鐔碱敊閸濆嫬濮﹂梺杞扮劍閸旀瑥鐣烽崼鏇炍╅柕澶樺枓閸嬫挸鈽夐姀锛勫幗闂侀潧绻嗛弲娑㈡倶闁秵鐓曢柣妯挎珪閻ㄦ垹绱掗鑲╁ⅵ鐎规洜鍠栭、鏇㈠焵椤掑啨浜归柟鐑樻尭娴滃綊姊洪崨濠勬噧妞わ富鍨伴埢宥夋晲閸滀焦瀵岄梺闈涚墕濡瑦寰勯崟顖涚厱闁挎繂绻掗崚鐗堛亜椤愩垻绠茬紒鍌涘笧閳ь剨缍嗘禍鐐烘偪閳ь剚淇婇悙顏勨偓鏍箰妤ｅ啫闂柕澶堝剻閿濆鏁嶉柣鎰ˉ閹疯櫣绱撻崒娆戝妽闁挎洍鏅涢埢鎾斥枎閹扳晙绨诲銈嗗姂閸╁嫬螣閳ь剟鎮楃憴鍕婵炶尙鍠栭妴浣肝旈崨顓狅紲濠电偞鍨堕敃鈺呭焵椤掍胶娲存慨濠冩そ濡啫鈽夊槌栧敽濠电姵顔栭崰鏍敋椤撶姴鍨濋柛顐熸噰閸嬫捇鏁愭惔鈩冪亶闂佺粯鎸鹃崰鏍蓟閺囷紕鐤€閻庯綆浜炴禒濂告⒑閸濆嫷鍎愰柛銊ユ健瀵鏁撻悩鎻掔獩濡炪倖鍔戦崹瑙勬叏閿曞倹鈷?            restoreStockAndRollbackUserFlag(order);

            return Result.ok(order);
        } finally {
            lock.unlock();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result refundPaidOrder(Long orderId) {
        if (orderId == null) {
            return Result.fail("ORDER_REFUND_FAILED");
        }
        Long userId = UserHolder.getUser().getId();
        RLock lock = redissonClient.getLock("lock:course:order:refund:" + orderId);
        lock.lock();
        try {
            CourseOrder order = getById(orderId);
            if (order == null) {
                return Result.fail("ORDER_NOT_FOUND");
            }
            if (!userId.equals(order.getUserId())) {
                return Result.fail("NO_PERMISSION_TO_REFUND");
            }
            if (order.getStatus() == null || order.getStatus() != ORDER_STATUS_PAID) {
                return Result.fail("ORDER_STATUS_INVALID_FOR_REFUND");
            }

            Integer bookingCount = lessonBookingMapper.selectCount(
                    Wrappers.<LessonBooking>query()
                            .eq("course_order_id", orderId)
                            .ne("status", BOOKING_CANCELLED)
            );
            if (bookingCount != null && bookingCount > 0) {
                return Result.fail("ORDER_BOOKED_CANNOT_REFUND");
            }
            if (order.getPayAmount() == null || order.getPayAmount() <= 0) {
                return Result.fail("INVALID_PAY_AMOUNT");
            }

            Course course = courseService.getById(order.getCourseId());
            if (course == null || course.getTalentId() == null) {
                return Result.fail("COURSE_OR_TALENT_INVALID");
            }
            com.skillshare.entity.Talent talent = talentService.getById(course.getTalentId());
            if (talent == null || talent.getUserId() == null) {
                return Result.fail("TALENT_INVALID");
            }

            // 1) 闂傚倸鍊搁崐鐑芥嚄閸洍鈧箓宕奸姀鈥冲簥闂佽澹嗘晶妤呭磻鐎ｎ喗鐓曟繛鎴濆船閻忕娀鏌涢妸锔剧疄闁哄矉绲借灒缁炬媽椴稿В宀勬⒑缁嬫鍎愰柟鐟版喘楠炲啯绂掔€ｎ偒妫冨┑鐐村灦鐪夌紒顕呭灣缁辨捇宕掑▎鎴濆闂侀潧娲﹂惄顖氱暦閹达箑绠荤紓浣骨氶幏娲⒑闂堚晛鐦滈柛娆忛叄瀵啿顭ㄩ崨顖滐紲闂佽壈澹堥崺鏍夋径鎰亗闁靛牆顦伴悡娑氣偓骞垮劚妤犳悂鐛Δ鍛厸闁告粈绀佹晶鎾煛鐏炲墽娲存い銏℃礋閹晠骞撻幒鎴渐濠电偛鐡ㄧ划宥囩矙閹达箑鐓橀柟杈惧瘜閺佸﹪鏌ｉ敐鍛伇妞ゆ挾鍘ч埞鎴︽偐椤愶絽娅氶梺绋款儐閹瑰洤顫忓ú顏勬嵍妞ゆ挾鍠撻崝瑙勭箾鐎涙鐭ら柛鎾跺枛瀹曟椽鍩€椤掍降浜滈柟鐑樺灥娴滅偤鏌￠埀顒勬偋閸垻顔曟繝銏ｆ硾椤戝洤煤鐎电硶鍋撶憴鍕８闁搞劌缍婇崺銉﹀緞閹邦剦娼婇梺缁樕戦鏍船閻㈠憡鈷掑ù锝囶焾椤ュ繘鏌ｉ幘宕囧ⅵ鐎规洑鍗冲浠嬵敇閻旇渹绨甸梻浣侯焾閻ジ宕戦悙鍝勭厱闁硅揪闄勯悡鐘绘煙椤撶喎绗掗柛鏃€宀搁弻鈩冩媴缁嬪簱鎸冪紓浣介哺鐢顭囪箛娑樜╃憸蹇涙偩婵傚憡鈷戦梺顐ゅ仜閼活垱鏅舵导瀛樼厸濞达綀顫夐崐鎰偓瑙勬磸閸ㄥジ藝鐎靛摜纾兼い鏇炴噹瀵噣鏌涢埞鎯т壕婵＄偑鍊栫敮鎺斺偓姘煎弮閹€斥枎閹寸姵锛忛梺鍝勵槹椤戞瑥危濞差亝鍊靛ù锝呭暙娴滃湱绱掓潏銊ョ瑨閾绘牠鏌嶈閸撶喕妫熼梻鍌氱墛缁嬫捇寮抽敃鍌涚厱妞ゆ劧绲剧粈鍐煕婵犲偆鐓奸柡灞剧洴婵＄兘濮€閳╁啰褰囨俊?
            Result outRes = walletService.refundOut(talent.getUserId(), order.getPayAmount(), orderId, "闂傚倸鍊峰ù鍥х暦閸偅鍙忛柟鎯板Г閳锋梻鈧箍鍎遍ˇ顖炲垂閸岀偞鐓熼柣鏃傤焾椤ュ鏌￠崱顓犵暤闁哄矉缍佸顒勫垂椤旇棄鈧垶姊虹紒妯虹瑨妞ゎ厾鍏樺璇差吋閸偅顎囬梻浣告啞閹稿鎮烽埡鍛槬?闂傚倸鍊搁崐宄懊归崶顒€违闁逞屽墴閺屾稓鈧綆鍋呭畷宀勬煙椤旇偐绉虹€规洦鍋婂畷鐔碱敆娴ｇ澹嶉梺璇插椤旀牠宕板Δ浣虹濠电姴娲ら拑鐔哥箾閹存瑥鐏╃紒鐘崇⊕閵囧嫰骞掗崱妞惧缂傚倷鑳剁€氬繘宕熼埡鈧花?");
            if (Boolean.FALSE.equals(outRes.getSuccess())) {
                return outRes;
            }
            Result inRes = walletService.refundIn(userId, order.getPayAmount(), orderId, "ORDER_REFUND");
            if (Boolean.FALSE.equals(inRes.getSuccess())) {
                throw new com.skillshare.exception.BusinessException("闂傚倸鍊搁崐鎼佸磹妞嬪孩顐介柨鐔哄Т绾惧鏌嶈閸撶喖寮诲☉姘ｅ亾閿濆骸浜濋悘蹇斿缁辨帞绱掑Ο鍏煎垱閻庤娲栧畷顒冪亽闂佸憡绻傜€氼剝顣介梻鍌氬€风粈渚€骞夐敓鐘冲仭闁靛鍎欏☉妯锋闁靛繒濮烽鍡涙偡濠婂懎顣奸悽顖涱殜瀵彃鈹戠€ｎ偆鍘撻悷婊勭矒瀹曟粓鎮㈤梹鎰畾闂佹眹鍨婚…鍫㈢不閿濆鐓熸俊顖氭惈閺嗚鲸銇? " + inRes.getErrorMsg());
            }

            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            order.setStatus(ORDER_STATUS_REFUNDED);
            order.setRefundTime(now);
            order.setUpdateTime(now);
            updateById(order);

            // 闂傚倸鍊搁崐椋庢濮樿泛鐒垫い鎺嶈兌閳藉鎮楀顒勫弰闁哄本绋掔换婵嬪礃椤忓棛鏉介柣搴㈩問閸犳捇宕濋幋鐐村弿闁逞屽墴閺屾洝绠涙繛鎯т壕鐎规洖娲ら柊閬嶆⒒閸屾瑧顦﹂柟璇х節楠炴劙宕卞☉妯煎姦濡炪倖甯掔€氼剟鎷戦悢鍏肩厪闁割偅绻嶅Σ褰掓煕鐎ｅ墎鍒伴棁澶愭煥濠靛棙鍣洪柛鐔哄仱閺屾稓鈧絻鍔岄崝婊兦庨崶褝韬い銏℃礋婵偓闁靛繒濮烽崢浠嬫煟鎼淬埄鍟忛柛鐘崇墵閹儵鎮℃惔锝嗘濠殿喗銇涢崑鎾淬亜閵忊剝顥堢€规洏鍔戦、娆撳床婢舵稓绡€婵﹦绮幏鍛存偡闁箑娈濈紓鍌欑椤戝棝宕归崸妤€绠栫憸鏃堢嵁濡吋瀚氶柤纰卞墮婵附淇婇悙顏勨偓鏍垂閻撳宫娑㈠礋椤掑偆娲搁梺璇″瀻閳ь剟寮ㄦ禒瀣厽闁归偊鍓欑痪褎銇勯妷褍浠遍柡灞剧⊕閹棃濮€閻橆偅鐏嗘俊銈囧Х閸嬫盯宕銉т簷闂備礁鎲℃笟妤呭储妤ｅ啫浼犳俊銈呮噺閻撶喖鏌ｅΟ鐓庡妺妞ゅ繒濞€閺屾稒鎯斿☉妯峰亾濡ゅ啫鍨濋柛顐犲劚閻掑灚銇勯幒鎴濐仾闁绘挾鍠栭弻锝呂熸径绋挎儓濡炪倧璁ｉ梽鍕崲濞戞矮鐒婇柡宥冨€曟禍鐐節閵忕姴顏柣鈺婂灠閻ｉ攱绺界粙鍨祮闂佺粯鍔楅弫濠氭偘閹剧粯鈷掑ù锝呮啞閸熺偤鏌涢弮鈧敋闁崇粯妫冨鎾偐閻㈢數鍔?
            if (order.getCourseId() != null) {
                userCourseService.revoke(userId, order.getCourseId());
            }

            // 4) 闂傚倸鍊搁崐鐑芥倿閿曞倸绠栭柛顐ｆ礀绾惧潡鏌熼幆鐗堫棄缁炬儳顭烽弻锝呂熼悡搴″闂佹寧绋戦崐鍨潖濞差亜鎹舵い鎾跺仜娴犳﹢姊虹€癸附婢樻慨鍌涱殽閻愭潙濮嶆鐐寸墬閹峰懘鎮锋０浣诡潟?+ 闂傚倸鍊搁崐鐑芥倿閿曞倸绠栭柛顐ｆ礀绾惧潡鏌熼幆鐗堫棄缁炬儳顭烽弻锝夊箛閻楀牊閿梺鎼炲妽缁诲牓骞冨Δ鈧埥澶娾枎濡厧濮洪梻浣哥－缁垰螞閸愵喖钃熺€广儱鐗滃銊╂⒑閸涘﹥灏版慨妯稿妿閸掓帞鈧綆浜堕崥瀣煕閳╁厾顏堬綖閿熺姵鈷戦悷娆忓閸熷繘鏌涢敐搴℃灍閻庨潧銈稿畷鍫曨敆娴ｅ弶瀚奸梻浣告啞缁嬫垿鈥﹂鈧埢鎾诲即閻旇櫣顔曢梺鍛婄懃椤р偓闁兼澘娼￠弻鐔碱敊閸濆嫬濮﹂梺杞扮劍閸旀瑥鐣烽崼鏇炍╅柕澶樺枓閸?            restoreStockAndRollbackUserFlag(order);

            return Result.ok(order);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Result queryMyOrders(Integer current, Integer pageSize, Integer status) {
        if (current == null || current < 1) {
            current = 1;
        }
        if (pageSize == null || pageSize < 1) {
            pageSize = 10;
        }
        // 闂傚倸鍊搁崐鎼佸磹閹间礁纾归柛婵勫劗閸嬫挸顫濋悡搴＄睄閻庤娲樼换鍫濐嚕閹绢喖顫呴柣妯挎珪琚ｅ┑鐘茬棄閺夊簱鍋撻幘缁樺殑闁割偅娲栭悡婵嬫煛閸愩劎澧涢柣鎾冲暟閹茬顭ㄩ崼婵堫槶濠殿喗顭堟禍顒勬儗濞嗗浚鐔嗛悹鍝勬惈椤︻剟鏌涚€ｎ偅宕岄柡浣瑰姈閹棃鍩勯崘顏冪敖缂傚倸鍊搁崐鎼佸磹閹间絸鍥偨缁嬭儻鎽曞┑鐐村灦缁酣鎮块埀顒勬⒑閻熸澘鈷旂紒杈╁枛閺佸秹宕熼鐙呯床闂備礁鎼崯鐘诲磻閹惧绠鹃柛蹇氬亹閹冲洭鏌涢埞鍨仾闁诡垱妫冩俊鎼佸Ψ瑜嶆慨鍫曟⒒娴ｅ憡鍟為柛鏃撶畵閹繝宕奸妷銉у姦濡炪倖甯婇懗鍫曞箠閸愨斂浜滄い鎾跺枎椤曟粓鏌ㄥ☉娆忓闁宠鍨垮畷銊╊敍濠婂嫭娅掓繝?
        pageSize = Math.min(pageSize, 50);

        Long userId = UserHolder.getUser().getId();
        Page<CourseOrder> page = query()
                .eq("user_id", userId)
                .eq(status != null, "status", status)
                .orderByDesc("create_time")
                .page(new Page<>(current, pageSize));

        List<CourseOrder> orders = page.getRecords();
        if (orders == null || orders.isEmpty()) {
            return Result.ok(Collections.emptyList(), page.getTotal());
        }

        Set<Long> courseIds = orders.stream().map(CourseOrder::getCourseId).filter(id -> id != null).collect(Collectors.toSet());
        Map<Long, Course> courseMap = courseIds.isEmpty()
                ? Collections.emptyMap()
                : courseService.listByIds(courseIds).stream().collect(Collectors.toMap(Course::getId, c -> c, (a, b) -> a));

        Set<Long> talentIds = courseMap.values().stream().map(Course::getTalentId).filter(id -> id != null).collect(Collectors.toSet());
        Map<Long, com.skillshare.entity.Talent> talentMap = talentIds.isEmpty()
                ? Collections.emptyMap()
                : talentService.listByIds(talentIds).stream().collect(Collectors.toMap(com.skillshare.entity.Talent::getId, t -> t, (a, b) -> a));

        List<CourseOrderListItemDTO> items = orders.stream().map(o -> {
            CourseOrderListItemDTO dto = new CourseOrderListItemDTO();
            dto.setOrderId(o.getId());
            dto.setStatus(o.getStatus());
            dto.setStatusText(orderStatusText(o.getStatus()));
            dto.setOrderType(o.getOrderType());
            dto.setPayAmount(o.getPayAmount());
            dto.setPayType(o.getPayType());
            dto.setCreateTime(o.getCreateTime());
            dto.setPayTime(o.getPayTime());
            dto.setRefundTime(o.getRefundTime());

            dto.setCourseId(o.getCourseId());
            Course c = o.getCourseId() == null ? null : courseMap.get(o.getCourseId());
            if (c != null) {
                dto.setCourseTitle(c.getTitle());
                dto.setTalentId(c.getTalentId());
                com.skillshare.entity.Talent t = c.getTalentId() == null ? null : talentMap.get(c.getTalentId());
                if (t != null) {
                    dto.setTalentName(t.getName());
                }
            }
            return dto;
        }).collect(Collectors.toList());

        return Result.ok(items, page.getTotal());
    }

    @Override
    public Result queryOrderDetail(Long orderId) {
        if (orderId == null) {
            return Result.fail("ORDER_REFUND_FAILED");
        }
        Long userId = UserHolder.getUser().getId();
        CourseOrder order = getById(orderId);
        if (order == null) {
            return Result.fail("ORDER_NOT_FOUND");
        }
        if (!userId.equals(order.getUserId())) {
            return Result.fail("NO_PERMISSION_TO_VIEW");
        }

        CourseOrderDetailDTO dto = new CourseOrderDetailDTO();
        dto.setOrderId(order.getId());
        dto.setUserId(order.getUserId());
        dto.setCourseId(order.getCourseId());
        dto.setOrderType(order.getOrderType());
        dto.setStatus(order.getStatus());
        dto.setStatusText(orderStatusText(order.getStatus()));
        dto.setPayAmount(order.getPayAmount());
        dto.setPayType(order.getPayType());
        dto.setCreateTime(order.getCreateTime());
        dto.setPayTime(order.getPayTime());
        dto.setLessonTime(order.getLessonTime());
        dto.setCompleteTime(order.getCompleteTime());
        dto.setRefundTime(order.getRefundTime());
        dto.setUpdateTime(order.getUpdateTime());

        if (order.getCourseId() != null) {
            Course c = courseService.getById(order.getCourseId());
            if (c != null) {
                dto.setCourseTitle(c.getTitle());
                dto.setTalentId(c.getTalentId());
                if (c.getTalentId() != null) {
                    com.skillshare.entity.Talent t = talentService.getById(c.getTalentId());
                    if (t != null) {
                        dto.setTalentName(t.getName());
                    }
                }
            }
        }

        // 婵犵數濮烽。钘壩ｉ崨鏉戠；闁告侗鍙庨悢鍡樹繆椤栨氨姣為柛瀣尭椤繈鎮℃惔銏壕闂備線鈧偛鑻晶鐗堛亜閵忕媴宸ラ柍璇茬Ч瀵挳鎮╅悽鐢靛幇闂傚倷绶￠崜娆戠矓閹绢喗鍊挎繛宸簼閻撴洟鏌熼弶鑳闁硅櫕鍔欒棟?
        LessonBooking booking = lessonBookingMapper.selectOne(
                Wrappers.<LessonBooking>query()
                        .eq("course_order_id", orderId)
                        .orderByDesc("id")
                        .last("limit 1"));
        if (booking != null) {
            dto.setBookingId(booking.getId());
            dto.setBookingStatus(booking.getStatus());
            dto.setRedeemCode(booking.getRedeemCode());
        }

        // 闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢敃鈧悿顕€鏌熼幆鐗堫棄闁哄嫨鍎甸弻鈥愁吋鎼粹€冲闂佽桨绀侀敃顏堝箖濮椻偓閹瑩骞撻幒鍡樺瘱闂備礁纾幊鎾剁矓瑜版帒钃熺€广儱顦悡娑樏归敐鍛暈婵炲牄鍔庣槐?
        if (order.getSlotId() != null) {
            TimeSlot slot = timeSlotService.getById(order.getSlotId());
            if (slot != null) {
                dto.setSlotId(slot.getId());
                dto.setSlotDate(slot.getSlotDate());
                dto.setStartTime(slot.getStartTime());
                dto.setEndTime(slot.getEndTime());
                dto.setSlotType(slot.getSlotType());
            }
        }

        return Result.ok(dto);
    }

    @Override
    public Result myOrderOverview() {
        Long userId = UserHolder.getUser().getId();
        List<Map<String, Object>> rows = getBaseMapper().countMyOrdersByStatus(userId);
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        java.util.Map<Integer, Long> counts = new java.util.HashMap<>();
        long total = 0L;
        if (rows != null) {
            for (Map<String, Object> r : rows) {
                if (r == null) continue;
                Object s = r.get("status");
                Object c = r.get("cnt");
                if (s == null || c == null) continue;
                Integer status;
                Long cnt;
                try {
                    status = Integer.valueOf(s.toString());
                    cnt = Long.valueOf(c.toString());
                } catch (Exception e) {
                    continue;
                }
                counts.put(status, cnt);
                total += cnt;
            }
        }
        data.put("counts", counts);
        data.put("total", total);
        return Result.ok(data);
    }

    private String orderStatusText(Integer status) {
        if (status == null) {
            return "UNKNOWN";
        }
        switch (status) {
            case ORDER_STATUS_PENDING_PAYMENT:
                return "PENDING_PAYMENT";
            case ORDER_STATUS_PAID:
                return "PAID";
            case ORDER_STATUS_BOOKED:
                return "BOOKED";
            case ORDER_STATUS_CANCELLED:
                return "CANCELLED";
            case ORDER_STATUS_COMPLETED:
                return "COMPLETED";
            case ORDER_STATUS_REFUNDED:
                return "REFUNDED";
            default:
                return "UNKNOWN(" + status + ")";
        }
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelTimeoutUnpaidOrder(Long orderId) {
        if (orderId == null) {
            return;
        }
        RLock lock = redissonClient.getLock("lock:course:order:cancel:" + orderId);
        lock.lock();
        try {
            CourseOrder order = getById(orderId);
            if (order == null) {
                return;
            }
            if (order.getStatus() == null || order.getStatus() != ORDER_STATUS_PENDING_PAYMENT) {
                return;
            }
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            order.setStatus(ORDER_STATUS_CANCELLED);
            order.setUpdateTime(now);
            updateById(order);
            restoreStockAndRollbackUserFlag(order);
        } finally {
            lock.unlock();
        }
    }

    /**
     * 闂傚倸鍊烽悞锕傚箖閸洖纾块柟鎯版绾惧鏌ｅΟ鐓庡妺闁挎稑鍊垮濠氬磼濮橆兘鍋撻崫銉㈠亾濮樼厧寮€规洘绻堝鍊燁檨婵炴挸顭烽弻娑樼暆閳ь剟宕戦悙鍝勭；閻庯綆鍠楅崑鈩冪箾閸℃绠版い蹇婃櫊閺屾盯寮埀顒€煤閻旇偐宓侀柡宥庡亐閸嬫挸鈽夊▍铏灩娴滄悂顢橀姀锛勫幗闁圭儤濞婂畷婵嬪箣閿曗偓閺嬩胶鈧箍鍎卞ú锝呪柦椤忓牊鐓曞┑鐘插閺嬪酣鏌ｅ┑鎰仸婵﹥妞介獮鏍倷閹绘帒袘闂備胶顭堥鍥磻閻旂厧绀?Lua 闂傚倸鍊烽懗鍫曞储瑜旈幃娲Ω瑜嶉弸鍫⑩偓骞垮劚閹锋垿鎳撻崹顔氬綊宕楅崗鑲╃▏缂備讲鍋撻柛鎰ㄦ櫇缁犻箖鏌涢埄鍐炬畼缂佺姵澹嗛埀顒侇問閸犳绻涙繝鍥ц摕闁挎繂顦儫闂侀潧顦崕鐑樼闁秵鈷戦梺顐ゅ仜閼活垱鏅堕婊呯＜妞ゆ棁鍋愭晶銏㈢磼椤旇娅囬柍褜鍓氱粙鎺椻€﹂崶顑锯偓鍛村蓟閵夈儳楠囬梺缁樺姈濞兼瑩藟鐎ｎ偁浜滈煫鍥ㄧ◥閹查箖鏌＄仦鍓р槈閾绘牕霉閿濆懏璐￠柨娑欐礋濮婃椽鏌呴悙鑼跺濠⒀屽灣缁辨帞鎷犻懠顒€顣洪梺宕囩帛濡啴寮崘顔肩＜婵ɑ澹欓弴銏♀拺闁告挻褰冩禍鐐烘煕閻樿櫕宕岀€规洝顫夌缓浠嬪川婵犲倷鍖栧┑鐐舵彧缂嶁偓婵☆偄瀚伴幃鐐寸鐎ｎ偆鍘?
     */
    private void restoreStockAndRollbackUserFlag(CourseOrder order) {
        if (order == null || order.getCourseId() == null || order.getUserId() == null) {
            return;
        }

        boolean isFlashOrder = false;
        if (order.getOrderType() != null) {
            isFlashOrder = (order.getOrderType() == 2);
        } else {
            isFlashOrder = flashCourseService.getById(order.getCourseId()) != null;
        }
        if (!isFlashOrder) {
            return;
        }

        flashCourseService.update()
                .setSql("stock=stock+1")
                .eq("course_id", order.getCourseId())
                .update();

        try {
            stringRedisTemplate.opsForValue().increment(FLASH_COURSE_STOCK_KEY + order.getCourseId(), 1);
        } catch (Exception e) {
            log.warn("闂傚倸鍊烽悞锕傚箖閸洖纾块柟鎯版绾惧鏌ｅΟ鐓庡妺闁挎稐绺糴dis闂傚倷绀佸﹢閬嶅储瑜旈幃娲Ω閳轰胶顔囬梺褰掓？閻掞箓宕戦妶澶嬬厪濠电姴绻掗悾杈╃磼閸撲礁浠辩€殿喖鐖煎畷濂割敃椤厼鍤遍柣? courseId={}, msg={}", order.getCourseId(), e.getMessage());
        }

        try {
            stringRedisTemplate.opsForSet().remove(FLASH_COURSE_ORDER_USER_SET_KEY + order.getCourseId(), order.getUserId().toString());
        } catch (Exception e) {
            log.warn("闂傚倸鍊烽悞锕傚箖閸洖纾块柟鎯版绾惧鏌ｉ幇鐗堟锭闁搞劍绻堥幃妤€鈽夊▎妯煎姺闂佸磭绮Λ鍐蓟瀹ュ牜妾ㄩ梺鍛婃尰濮樸劎鍒掔€ｎ亶鍚嬮柛鈩兠～锟犳⒑鐟欏嫷鍟忛柛锝庡枟鐎靛ジ宕堕浣叉嫼闂佸憡绋戦…顒€鈻撻弴鐔虹闁告瑥顧€閼板潡鏌熼鍝勫姦闁轰焦鍔欏畷鍫曞Ω閵夘喒鍋撳☉銏♀拺闁告繂瀚峰Σ濂告煥閻旀潙鍔滅紒鍌氱У缁轰粙宕ㄦ繝鍌欏寲? courseId={}, userId={}, msg={}", order.getCourseId(), order.getUserId(), e.getMessage());
        }
    }

    private CourseOrder createFlashCourseOrderSync(CourseOrder order) {
        Long userId = order.getUserId();
        RLock lock = redissonClient.getLock("lock:course:order:" + userId);
        lock.lock();
        try {
            CourseOrder existing = getById(order.getId());
            if (existing != null) {
                return existing;
            }
            proxy.createCourseOrder(order);
            CourseOrder saved = getById(order.getId());
            if (saved == null) {
                throw new IllegalStateException("flash order was not persisted");
            }
            return saved;
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public void createCourseOrder(CourseOrder courseOrder) {
        if (courseOrder == null || courseOrder.getUserId() == null || courseOrder.getCourseId() == null) {
            log.error("闂傚倸鍊峰ù鍥х暦閸偅鍙忛柟鎯板Г閳锋梻鈧箍鍎遍ˇ顖炲垂閸岀偞鐓熼柣鏃傤焾椤ュ鏌￠崱顓犵暤闁哄矉缍佸顒傛崉閵婏富鍞告繝纰樺墲瑜板啴鎮ч幘璇茶摕婵炴垯鍩勯弫鍐煏閸繃鍣洪柣搴ゆ缁辨挻鎷呮禒瀣懙闂佺粯顨嗙划搴∥ｉ幇鏉跨閻犲洩灏欓敍婊冣攽椤旀枻渚涢柛妯圭矙瀹曟洟骞樼紒妯锋嫼濠电偠灏畷鐢稿储濞戙垺鐓曢柕濞у嫭姣勭紓渚囧枦椤曆囧煡婢舵劕顫呴柣妯垮皺閻涒晠姊婚崒娆戣窗闁告瑥绻樺浠嬪礋椤栨稑鍓瑰┑掳鍊曢幊蹇涙偂閻旂厧绠规繛锝庡墮閻忣噣鏌嶉娑欑闁靛洤瀚版俊鎼佸Ψ閿旂粯锛嗘俊鐐€戦崹娲偡閵夆晜鍋╂繝闈涱儏缁€瀣亜閹哄秶鍔嶉柣婵愬亰濮婅櫣鎷犻懠顒傤唺闂佺顑囨慨鐢稿箞閵娾晛围闁搞儻绲芥禍鐐叏濮楀棗澧扮紒澶嬫そ閺屸€崇暆鐎ｎ剛袦闂佽桨鐒﹂崝娆忕暦濮椻偓婵℃悂濡烽妷顔界稉婵犵绱曢崑鎴﹀磹瑜旈幊娆掋亹閹烘垹鏌ч梺缁橆焾椤曆呯不? {}", courseOrder);
            return;
        }
        // 濠电姴鐥夐弶搴撳亾濡や焦鍙忛柣鎴ｆ绾剧粯绻涢幋娆忕仼缁惧墽鎳撻埞鎴︽偐瀹曞浂鏆￠梺绋款儍閸婃繈寮婚悢鍛婄秶濡わ絽鍟宥夋⒑閸濆嫭濯奸柛鎾村哺楠炲牓濡搁妷顔藉缓闂佺硶鍓濋〃鍛达綖椤忓牊鈷戠紒瀣皡瀹搞儳鈧娲﹂崜鐔煎春閵夛箑绶為柟閭﹀墰椤旀帒顪冮妶鍡欏闁活収鍠楃粩鐔煎即閵忊檧鎷绘繛杈剧到閹诧繝骞嗛崼鐔翠簻闁挎棁顕ф禍鎵偓瑙勬礃缁矂鍩為幋锕€閱囬柕蹇嬪灮閸樼娀姊绘担铏瑰笡闁搞劎鍘ц灋闁告洦鍘炬稉宥夋煙閻戞ɑ灏ù婊勭矒閺屸€愁吋鎼粹€茬盎婵炲濮电划宥囨崲濞戙垹宸濇い鎰╁灮娴犵厧顪冮妶搴″绩婵炲娲熼獮鎴﹀礋椤栨稒鍎梺鍛婃尰閸斞呭緤娴犲鐓橀柟杈惧瘜閺佸﹪鏌涜箛鏇炲付闁哄濞€濮?闂傚倸鍊搁崐鎼佸磹閻戣姤鍊块柨鏇氶檷娴滃綊鏌涢幇鍏哥敖闁活厽鎹囬弻鐔虹磼閵忕姵娈欓梺鎼炲労閸撴瑧绮婚悽鍛婄厵闁告繂瀚ˉ鐐淬亜椤愩垻效婵﹥妞藉畷婊堝箵閹哄秴顥氱紓鍌欐祰瀵挾鍒掑▎鎾崇畺婵°倕鎷嬮弫鍥煏韫囥儳纾块柛妯绘倐濮婃椽宕ㄦ繝鍌毿曢梺鍛婄懃闁帮絽鐣烽鐐茬倞闁冲搫鍟伴敍婊堟煛婢跺﹦澧戦柛鏂挎捣缁鎮欓幖顓燁啍闂佺粯鍔栧娆愭叏閸懇鍋撻崹顐ｇ凡閻庢凹鍙冮獮鍡涘籍閸偅鏅╅梺绋跨箳閸樠囧焵椤掍焦绀嬫慨濠勭帛閹峰懘宕ㄦ繝鍌涙畼婵＄偑鍊戦崝灞轿涘Δ鈧畵鍕磽娓氬洤鐏″┑鐐诧工椤繐煤椤忓嫬绐涙繝鐢靛仦鐢晜绂嶉鍫濈伋闁挎洖鍊归崐濠氭煢濡警妯€婵?
        if (courseOrder.getId() != null && getById(courseOrder.getId()) != null) {
            log.debug("闂傚倸鍊峰ù鍥х暦閸偅鍙忛柟鎯板Г閳锋梻鈧箍鍎遍ˇ顖炲垂閸岀偞鐓熼柣鏃傤焾椤ュ鏌￠崱顓犵暤闁哄矉缍佸顒€鈻庨悙顒傛瀮闂備礁鎽滈崰搴ㄥ箠濮椻偓瀵鎮㈤搹鍦紲濠碘槅鍨靛▍锝夘敄閸岀偞鈷戦柛锔诲幗濞呮洖鈹戦悙鈺佷壕闂備礁鎼張顒勬儎椤栫偛鏋侀柛宀€鍋為崵鎺楁煏閸繃鍣归弶鍫濇噽缁辨捇宕掑▎鎰偘婵＄偞娼欓幗婊堝箲閵忋倕閱囬柕澶涚畱娴犳帒顪冮妶鍡樼５闁稿鎸鹃埀顒冾潐濞叉鏁幒妞烩偓锕傚Ω閳轰礁绐涘銈嗘濡嫰宕濆鈧缁樻媴閽樺鎯炴繝娈垮枟閹告娊鐛弽顓ф晝闁挎棁妫勬禒楣冩⒑閹肩偛鍔楅柡鍛矊閻ｇ兘寮婚妷锔惧幈闂侀€涘嵆濞佳囧几閻斿吋鐓涢柛婊€绀佹晶鎾煙椤旂瓔娈滅€规洜鍏橀、姗€鎮㈡笟顖氭櫆derId={}", courseOrder.getId());
            return;
        }

        Long userId = courseOrder.getUserId();

        // 闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢妶鍡椾粡濡炪倖鍔х粻鎴犲閸ф鐓欑紓浣靛灩濞呮﹢鏌℃担鍓插剱濞ｅ洤锕俊鍫曞川椤撶喐顔夊┑鐘愁問閸ㄤ即濡堕幖浣歌摕闁哄浄绱曢悿鈧梺鍝勬川閸婎偊濮€閵忋垻锛滈梺閫炲苯澧伴柍褜鍓ㄧ紞鍡涘窗濡ゅ懏鍋傞柕澶涘缁犻箖鏌熺€电浠ч柟鍐叉椤法鎲撮崟鐢靛姺闂佺懓寮堕幃鍌炵嵁鎼淬垻绡€闁稿本绋掗幃娆戠磽娴ｅ搫顎岄柛銊ョ埣瀵濡搁埡浣虹潉闂佹悶鍎洪悡鍫澪涢崟顖涒拺缂備焦锚缁楁帗銇勯鐘插幋鐎殿喛顕ч鍏煎緞婵烆潿鍔戦弻銊╁棘閸喒鎸冮梺缁樻尫缁€渚€鍩為幋锔藉亹妞ゆ劦婢€婢规洘淇婇悙顏勨偓鏍箰閸洖鍨傜憸鐗堝笚閸庢淇婇妶鍛櫤闁绘挻绋撻埀顒€绠嶉崕閬嶅疮椤愶絼绻嗛柛褎顨呴悿?闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢敂钘変罕濠电姴锕ょ€氼噣銆呴崣澶堜簻闊洦鎸炬晶鏇㈡煟閹烘垹浠涢柕鍥у楠炲鏁愰崱鈺傤棄濠电偛鐡ㄧ划宥夊磿閹惰棄鐓橀柟杈鹃檮閸婄兘鏌涘▎蹇ｆ▓婵☆偓绠撳鐑樻姜閹殿喛绐楅梺闈╃秶缂嶄礁鐣峰ú顏勭劦妞ゆ帊闄嶆禍婊堟煙閸濆嫮啸闁稿繐鐬肩槐鎺楁偐閹存劖鍨归幑銏犫槈閵忕娀鍞堕梺缁樻椤ユ挻绂掗幘顔界厽闁规儳宕埀顒佺箞瀵鏁撻悩鑼槹濡炪倖鍔戦崐妤咁敊婵犲洦鈷戠€规洖娲﹂崵鈧梺缁橆殕閹瑰洭鐛崘顏呭枂闁告洦鍓欓鎾绘⒒閸屾氨澧涚紒瀣尰缁傛帗绺介崨濠傗偓鐢告偡濞嗗繐顏紒鈧崼銉︾厱闁绘ê纾晶鐢碘偓娈垮櫘閸嬪嫰顢樻總绋跨倞闁挎棁妫勬刊浼存⒒娴ｈ棄袚闁挎碍銇勯敂璇茬仯缂侇噮鍙冮獮鎺懳旀担鍝勫箺闂備胶绮…鍫㈠垝妤ｅ啫绀傞悘鐐板嫎娴滄粍銇勯幘璺轰户濠⒀嶇秮閺屾洟宕堕妸銉ヮ潚閻庤娲橀崕濂杆囬鎴掔箚?闂傚倸鍊搁崐鎼佸磹妞嬪孩顐介柨鐔哄Т绾惧鏌嶈閸撶喖寮诲☉姘ｅ亾閿濆骸浜濋悘蹇斿缁辨帞绱掑Ο鍏煎垱閻庤娲栧畷顒冪亽闂佸憡绻傜€氼剝顣介梻鍌氬€峰ù鍥敋閺嶎厼绐楁俊銈呮噷閳ь剙鍟换婵嬪炊瑜戦幗鏇㈡煟韫囨洖浠ч柣鈩冩瀹曘儳鈧綆鍠楅悡鏇㈡煃閳轰礁鏋ら柣鎺嶇矙閺屾稑螣鐠囨彃顫嶇紓浣虹帛閻╊垶鐛€ｎ喗鍊烽柡澶嬪灩椤ｅ弶淇婇悙顏勨偓鏍垂閻㈢绠犻幖娣妽閸?
        int count = query()
                .eq("user_id", userId)
                .eq("course_id", courseOrder.getCourseId())
                .and(w -> w.isNull("status").or().notIn("status", ORDER_STATUS_CANCELLED, ORDER_STATUS_REFUNDED))
                .count();
        if (count > 0) {
            log.error("User already has an active order");
            return;
        }

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        if (courseOrder.getStatus() == null) {
            courseOrder.setStatus(ORDER_STATUS_PENDING_PAYMENT);
        }
        if (courseOrder.getCreateTime() == null) {
            courseOrder.setCreateTime(now);
        }
        courseOrder.setUpdateTime(now);

        // 闂傚倸鍊峰ù鍥х暦閸偅鍙忕€规洖娲﹂浠嬫煏閸繃澶勬い顐ｆ礋閺岋繝宕堕妷銉т痪闂佺顑傞弲婵堟閹惧瓨濯撮柤娴嬪墲閸ㄥ灝鐣烽弴銏″亜闁稿繗鍋愰崢鎼佹⒑缁嬫寧婀伴柤褰掔畺閸╂盯寮崼鐔蜂缓濡炪倖鐗楃粙鎾趁虹€涙ɑ鍙忓┑鐘插暞閵囨繄鈧娲╃徊鎯ь嚗閸曨剛绡€闁告洦浜炵粈澶娾攽?
        if (courseOrder.getPayAmount() == null) {
            Course course = courseService.getById(courseOrder.getCourseId());
            if (course == null) {
                log.error("闂傚倸鍊峰ù鍥х暦閸偅鍙忛柡澶嬪殮濞差亜围闁糕剝蓱閻濋攱绻涚€电孝妞ゆ垵鎳橀幃鈥斥攽鐎ｎ偆鍘遍棅顐㈡处閼圭偓绂嶈ぐ鎺撶厓缂備焦蓱閳锋帡鏌嶈閸撴瑧绮诲澶婄？闂侇剙绉寸粻鐘绘煙閻楀牊绶茬紒鐘虫そ閺岋絽螣閼测晛绗￠梺缁樻尰濞茬喖寮婚妸鈺佺睄闁搞儜鍐╁劒闂備礁鎲¤摫缂侇喖娴峰Σ鎰板箳閹惧绉堕梺闈浤涢崨顖涙緰闂佽瀛╅鏍闯椤曗偓瀹曟娊鏁愭径濠勭暫闂佸疇妗ㄩ懗鍫曞汲閿曞倹鐓曢柕澶涚到閸旀鏌涚€ｎ偅灏扮紒缁樼箞瀹曞爼濡歌楠炲牓姊绘担鍛婅础闁稿簺鍊濋獮鎰偅閸愩劎鍙€婵犮垼娉涢惉鑲╁娴犲鐓曢悘鐐插⒔閳洟鎮樿箛鏇熸毈闁哄瞼鍠庨悾锟犳焽閿曗偓閸撹埖绻濆▓鍨灀闁稿鎹囧铏圭磼濮楀棛鍔搁柣蹇撶箲閻熲晞妫熸繛瀵稿帶閻°劑鍩涢幋锔界厵缂佸瀵ч幑锝夋煃閽樺妯€闁哄矉缍侀弫鎰板炊閵娧屽敹urseId={}", courseOrder.getCourseId());
                return;
            }
            courseOrder.setPayAmount(course.getPrice());
        }

        // 闂傚倸鍊搁崐椋庣矆娴ｉ潻鑰块梺顒€绉查埀顒€鍊块、娆撳箚瑜忕粵蹇旂箾鐎电孝妞ゆ垵鎳樺濠氼敍閻愬鍘介梺鐟邦嚟閸婃牠骞嬮敃鈧壕鍧楁煟閺傚灝鎮戦柣鎾寸懇閺岀喖顢涢崱妤佸珔缂佽京鍋ゅ?
        boolean success = flashCourseService.update().setSql("stock=stock-1")
                .eq("course_id", courseOrder.getCourseId()).gt("stock", 0).update();
        if (!success) {
            log.error("Out of stock");
            return;
        }

        save(courseOrder);
    }
}
