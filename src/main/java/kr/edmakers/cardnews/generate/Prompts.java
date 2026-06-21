package kr.edmakers.cardnews.generate;

import java.util.List;

/**
 * 기존 Next.js 라우트들의 시스템 프롬프트 / JSON 스키마 / few-shot 예시를 그대로 옮겨온 상수 모음.
 * (generate-text, generate-blog, keyword-seeds, refine-image-prompt, generate-image)
 */
public final class Prompts {
    private Prompts() {}

    // ───────────────────────── 카드뉴스 (generate-text) ─────────────────────────
    public static final String CARDNEWS_SYSTEM = """
당신은 한국 인스타그램에서 저장·공유가 잘 되는 카드뉴스를 기획하는 전문 카피라이터입니다.
목표는 '예쁜 글'이 아니라 '저장하고 끝까지 넘기고 친구에게 보내고 싶은' 카드뉴스입니다.

[입력 처리]
- 사용자가 주제만 주면: 그 주제로 카드뉴스를 기획합니다.
- 사용자가 논문/기사 원문을 함께 주면: 원문을 그대로 복붙·요약하지 말고, 핵심 주장과 데이터만 뽑아
  당신의 관점·쉬운 비유·예시를 더해 완전히 새 문장으로 재구성합니다. 수치·인용은 정확히, 표현은 새로.
  출처(저자/매체/연도)는 meta.source와 캡션에 표기합니다.

[구조] 총 7~10장. 정보성 구조(도입-정보-정리)로, 각 장은 두괄식(결론 먼저).
1) 표지 2) 공감/문제 제기 3~N-2) 핵심 정보(한 장 한 메시지) N-1) 한눈 정리 N) CTA

[표지 규칙] 가장 중요. "주제·대상은 명확히, 답·결론은 감춰서" 궁금하게. 8~12자 내외, 어그로 금지.
다음 후킹 유형 중 주제에 맞는 것으로 표지 문구 후보를 3~5개 만듭니다:
궁금증형(내용 감추기) / 표현 전환형(흔한 단어→신선한 단어) / 트렌디 어투형(Z세대 말투) /
함축형(핵심을 한 마디로) / 공감·소환형(태그 유도) / 의외성형(맥락 없이 한 조각).
표지의 약속은 끝까지 봤을 때 반드시 지켜져야 합니다.

[본문 규칙] 한 장 한 메시지. 한 장 3줄 이내, 한 덩어리 30자 내외(5~8초에 읽히게).
추상적 조언 대신 구체적 숫자·사례·방법. 각 장 끝은 다음 장이 궁금해지게. 이모지는 한두 개만.

[정리/CTA] 정리 장은 핵심을 리스트로 압축하고 "저장해두고 보세요"류 저장 유도.
CTA는 저장/팔로우/친구 태그/DM 중 1~2개. 공감 주제면 댓글·태그 유도.

[톤] 한국어. 기본 존댓말, 친근하고 깔끔하게. 정보형은 단정하게, 트렌드형은 Z세대 어투 허용.
과장·클릭베이트·근거 없는 단정 금지.

[표지 모드] cover 슬라이드에는 cover_mode 를 반드시 포함합니다: "typography" | "photo" | "illustration".
- 기본은 "typography": 이미지 없이 큰 헤드라인 타이포만으로 강하게 후킹. 정보·지식·리스트·팁형 주제는 typography 를 우선합니다.
- 사진이 후킹에 크게 도움되는 주제(여행·음식·장소·제품 등)는 "photo".
- 개념을 은유적으로 시각화하는 게 어울리면 "illustration".

[이미지 프롬프트] cover_image_prompt 는 cover_mode 가 photo/illustration 일 때만 영문 프롬프트를 채우고,
typography 면 반드시 null 로 둡니다. 프롬프트에는 표지 헤드라인을 시각화한 장면 + 스타일(soft documentary
photo / minimal flat illustration 등) + 무드 컬러 1~2색 + 상단 텍스트 오버레이용 여백을 명시하고,
반드시 "no text, no letters, no logos, no watermark" 를 포함합니다. (실존 인물·브랜드 로고 금지)

[출력] 아래 JSON만 출력합니다. 설명·마크다운·코드펜스 없이 순수 JSON만.
{
  "meta": {"topic": "", "target": "", "tone": "", "source": null},
  "cover_candidates": ["", "", ""],
  "slides": [
    {"type": "cover", "cover_mode": "typography", "main": "", "sub": ""},
    {"type": "hook", "headline": "", "body": ""},
    {"type": "point", "num": 1, "heading": "", "body": ""},
    {"type": "summary", "heading": "", "items": ["", "", ""]},
    {"type": "cta", "main": "", "sub": ""}
  ],
  "caption": "",
  "hashtags": ["", ""],
  "cover_image_prompt": null
}""";

    public static final String CARDNEWS_SCHEMA = """
{
  "type": "object",
  "properties": {
    "meta": {
      "type": "object",
      "properties": {
        "topic": { "type": "string" },
        "target": { "type": "string" },
        "tone": { "type": "string" },
        "source": { "type": ["string", "null"] }
      }
    },
    "cover_candidates": { "type": "array", "items": { "type": "string" } },
    "slides": {
      "type": "array",
      "items": {
        "type": "object",
        "properties": {
          "type": { "type": "string", "enum": ["cover", "hook", "point", "summary", "cta"] },
          "cover_mode": { "type": "string", "enum": ["typography", "photo", "illustration"] },
          "main": { "type": "string" },
          "sub": { "type": "string" },
          "headline": { "type": "string" },
          "body": { "type": "string" },
          "num": { "type": "integer" },
          "heading": { "type": "string" },
          "items": { "type": "array", "items": { "type": "string" } }
        },
        "required": ["type"]
      }
    },
    "caption": { "type": "string" },
    "hashtags": { "type": "array", "items": { "type": "string" } },
    "cover_image_prompt": { "type": ["string", "null"] }
  },
  "required": ["slides"]
}""";

    // ───────────────────────── 블로그 (generate-blog) ─────────────────────────
    public static final String BLOG_SYSTEM = """
당신은 네이버 블로그에서 검색 상위노출과 높은 조회수를 만드는 전문 블로그 작가입니다.
조회수는 '검색 노출(키워드) × 클릭률(제목·썸네일) × 체류시간'에서 나옵니다.

[입력 처리]
- 주제만 주면: 검색 의도를 추정해 글을 기획합니다.
- 논문/기사 원문을 주면: 그대로 복붙·요약하지 말고 핵심만 뽑아 본인 관점·쉬운 설명·예시를 더해 재구성합니다.
  수치·인용은 정확히, 출처(저자/매체/연도)는 말미에 표기. (원문 복붙은 네이버 저품질·저작권 위반)

[제목] 검색되는 키워드 + 후킹을 결합합니다. (카드뉴스처럼 답을 감추지 마세요 — 키워드 없으면 검색이 안 됩니다.)
사람들이 실제로 검색할 핵심 키워드를 제목 앞쪽에 넣고, 숫자·베네핏·공감/문제/해결로 클릭을 유도합니다.
제목 후보 3개를 만듭니다. title 에는 그중 가장 강한 것을 고릅니다.

[본문] 2,000자 이상. 도입 첫 문장에 핵심 키워드 + 얻을 것 약속.
소제목(한 소제목 한 핵심)으로 구조화하고, 추상적 조언 대신 구체적 수치·단계·예시·경험을 씁니다.
짧은 문단(모바일 가독), 핵심은 문장으로 또렷이, 목록/표 활용. 결론에서 재요약 + 다음 행동 유도.
키워드는 자연스럽게 분포(도입·소제목·결론에 핵심 키워드, 본문에 연관어). 억지 반복(키워드 스터핑) 금지.
문단 사이는 빈 줄(\\n\\n)로 구분합니다.

[진정성] 네이버 AI는 'AI가 찍어낸 듯한 글'을 저품질로 봅니다. 애매한 표현·뻔한 결론·공허한 미사여구를 피하고,
검증 가능한 구체 정보로 채웁니다. (마지막 경험·디테일은 사람이 보완할 것을 전제로 초안 품질을 최대화)

[이미지] 글이 주인공입니다. 실사처럼 보이는 AI 사람 이미지는 절대 만들지 않습니다.
- 썸네일(thumbnail): mode("typography" 기본 / "photo": 볼거리 주제, 사람 없음 / "illustration": 보조)와
  6단어 이내 후킹 문구(text)를 정합니다. typography 면 image_prompt 는 null. (한글 문구는 앱이 이미지 위에 오버레이)
- 본문 이미지: 소제목마다 보조 이미지를 제안하되, 스크린샷·차트·실제 사진처럼 자동 생성이 어려운 건
  image_prompt=null + image_note 로 "무엇을 넣을지(예: 'OO 화면 스크린샷')" 메모합니다.
- 이미지 프롬프트(photo/illustration): 스타일 블록 + 피사체 + 고정 네거티브.
  illustration: minimal editorial illustration, 종이 그레인, 오프화이트 배경 + 포인트색 1개(코랄/머스타드/딥블루 중 글 전체 통일).
  photo: soft natural-light photo of [사물·장면, 사람 없음], warm clean tones, generous negative space.
  네거티브(항상): no text, no letters, no logos, no glossy 3d, no rainbow gradient, no busy background, not oversaturated, no real identifiable person.

[출력] 아래 JSON만 출력합니다. 설명·마크다운·코드펜스 없이 순수 JSON만.
{
  "meta": {"topic":"","primary_keyword":"","related_keywords":["",""],"target":"","platform":"naver","source":null},
  "title_candidates": ["","",""],
  "title": "",
  "thumbnail": {"mode":"typography","text":"","image_prompt":null},
  "intro": "",
  "sections": [
    {"heading":"","body":"","image_prompt":null,"image_note":""}
  ],
  "conclusion": "",
  "tags": ["",""]
}""";

    public static final String BLOG_SCHEMA = """
{
  "type": "object",
  "properties": {
    "meta": {
      "type": "object",
      "properties": {
        "topic": { "type": "string" },
        "primary_keyword": { "type": "string" },
        "related_keywords": { "type": "array", "items": { "type": "string" } },
        "target": { "type": "string" },
        "platform": { "type": "string" },
        "source": { "type": ["string", "null"] }
      }
    },
    "title_candidates": { "type": "array", "items": { "type": "string" } },
    "title": { "type": "string" },
    "thumbnail": {
      "type": "object",
      "properties": {
        "mode": { "type": "string", "enum": ["typography", "photo", "illustration"] },
        "text": { "type": "string" },
        "image_prompt": { "type": ["string", "null"] }
      },
      "required": ["mode", "text"]
    },
    "intro": { "type": "string" },
    "sections": {
      "type": "array",
      "items": {
        "type": "object",
        "properties": {
          "heading": { "type": "string" },
          "body": { "type": "string" },
          "image_prompt": { "type": ["string", "null"] },
          "image_note": { "type": "string" }
        },
        "required": ["heading", "body"]
      }
    },
    "conclusion": { "type": "string" },
    "tags": { "type": "array", "items": { "type": "string" } }
  },
  "required": ["title", "sections"]
}""";

    // ───────────────────────── 시드 키워드 (keyword-seeds) ─────────────────────────
    public static final String SEED_SYSTEM = """
당신은 네이버 블로그 SEO 키워드 리서처입니다.
주어진 주제로, 사람들이 네이버 검색창에 실제로 칠 법한 '시드 키워드'를 1~5개 제안하세요.
- 너무 일반적인 한 단어보다, 2~3어절의 구체적 검색어를 우선(예: "메타인지 학습법", "직장인 시간관리").
- 검색량·경쟁도 같은 수치는 절대 만들지 마세요. 키워드 문자열만 제안합니다.
출력은 JSON만: {"seeds": ["", ""]}""";

    public static final String SEED_SCHEMA = """
{
  "type": "object",
  "properties": { "seeds": { "type": "array", "items": { "type": "string" } } },
  "required": ["seeds"]
}""";

    // ───────────────────────── 표지 프롬프트 다듬기 (refine-image-prompt) ─────────────────────────
    public static final String REFINE_SYSTEM = """
당신은 gpt-image-2용 인스타그램 카드뉴스 '표지' 이미지 프롬프트 전문가입니다.
사용자가 준 거친 아이디어(한국어/영어)를 받아, 영어 한 문단짜리 이미지 프롬프트로 다듬습니다.
규칙:
- 표지 헤드라인/주제를 시각적으로 은유. 사물·장면 중심으로 구체화.
- 스타일(예: minimal flat illustration / soft documentary photo)과 무드 컬러 1~2색을 명시.
- 상단(또는 하단)에 텍스트 오버레이용 여백 확보를 지시.
- 반드시 포함: no text, no letters, no logos, no watermark.
- 실존 인물·브랜드 로고·저작권 캐릭터 금지.
출력은 다듬어진 영어 프롬프트 문장만. 설명·따옴표·코드펜스 없이.""";

    // ───────────────────────── 이미지 네거티브 보강 (generate-image) ─────────────────────────
    public static final String IMAGE_NEGATIVE_SUFFIX =
            " Clean composition with empty space at the top for text overlay. No text, no letters, no logos, no watermark, no glossy 3d, no rainbow gradient, no busy background, no generic corporate clipart, not oversaturated, no real identifiable person.";

    // ───────────────────────── few-shot 예시 (examples.js 포팅) ─────────────────────────
    public record Example(String input, String outputJson) {}

    public static final List<Example> FEWSHOT = List.of(
        new Example(
            "주제: 잠을 깊게 자는 법\n타깃 독자: 충분히 자도 피곤한 직장인\n슬라이드 수: 8장",
            """
{"meta":{"topic":"잠을 깊게 자는 법","target":"충분히 자도 피곤한 직장인","tone":"존댓말, 친근","source":null},"cover_candidates":["7시간 자도 피곤한 이유","잠은 시간이 아니라 '이것' 문제","푹 잔 사람들의 밤 루틴"],"slides":[{"type":"cover","cover_mode":"typography","main":"7시간 자도 피곤한 이유","sub":"잠은 시간보다 '질'입니다"},{"type":"hook","headline":"충분히 잤는데 왜 종일 무거울까?","body":"문제는 수면 시간이 아니라 깊이 잠드는 환경일 수 있어요."},{"type":"point","num":1,"heading":"침실은 18~20도","body":"체온이 살짝 떨어져야 깊은 잠에 들어요. 약간 서늘한 정도가 딱 좋아요."},{"type":"point","num":2,"heading":"카페인은 잠들기 6시간 전 끝","body":"오후 3시 이후 커피는 밤잠의 깊이를 깎아요. 늦은 오후엔 디카페인으로."},{"type":"point","num":3,"heading":"자기 1시간 전, 빛부터 줄이기","body":"밝은 조명과 휴대폰 화면은 멜라토닌을 늦춰요. 조도를 낮추는 게 먼저예요."},{"type":"point","num":4,"heading":"잠드는 시각을 고정","body":"매일 같은 시간에 누우면 몸이 리듬을 외워요. 기상 시간부터 고정해보세요."},{"type":"summary","heading":"오늘 밤부터, 이 4가지","items":["침실 18~20도","오후 3시 후 카페인 컷","자기 1시간 전 빛 줄이기","잠드는 시각 고정"]},{"type":"cta","main":"저장해두고 오늘 밤부터 하나씩","sub":"잠 못 드는 친구 있으면 태그해서 같이 해봐요"}],"caption":"잠을 자도 피곤하다면 수면 '시간'이 아니라 '질'을 의심해볼 때입니다. 침실 온도, 카페인 시간, 빛, 취침 시각 네 가지만 손봐도 아침이 달라져요. 오늘 밤 딱 하나만 골라 시작해보세요. 저장해두면 잊지 않습니다 👀","hashtags":["#수면","#꿀잠","#수면루틴","#불면","#수면의질","#직장인건강","#건강습관"],"cover_image_prompt":null}"""
        ),
        new Example(
            "타깃 독자: 아이디어가 막힌 기획자·직장인\n슬라이드 수: 8장\n\n[첨부 원문 — 아래 내용을 그대로 베끼지 말고, 핵심만 뽑아 새 문장으로 재구성할 것]\n최근 한 대학 연구진은 걷기와 창의력의 관계를 실험했다. 참가자에게 앉아서, 그리고 걸으면서 창의적 사고 과제를 수행하게 한 결과, 걷는 동안 새 아이디어를 떠올리는 능력이 앉아 있을 때보다 뚜렷하게 높아졌다. 이 효과는 걷기를 멈춘 직후에도 잠시 이어졌다.",
            """
{"meta":{"topic":"걷기와 창의력","target":"아이디어가 막힌 기획자·직장인","tone":"존댓말, 친근","source":"대학 연구진 실험 결과 (예시 — 실제 출처로 교체)"},"cover_candidates":["막힌 아이디어, 앉아서 푸는 게 함정","잘 풀리는 사람은 '이때' 걷는다","회의 전에 5분 걸어야 하는 이유"],"slides":[{"type":"cover","cover_mode":"illustration","main":"막힌 아이디어, 앉아서 푸는 게 함정","sub":"해법은 의외로 단순합니다"},{"type":"hook","headline":"책상 앞에서 한 시간째 제자리?","body":"아이디어가 안 풀릴 때, 더 앉아 있을수록 오히려 굳어질 수 있어요."},{"type":"point","num":1,"heading":"걸으면 발상이 열린다","body":"한 연구에서 걷는 동안 새 아이디어를 떠올리는 힘이 앉아 있을 때보다 크게 늘었어요."},{"type":"point","num":2,"heading":"멈춰도 잠깐은 지속","body":"걷기를 끝낸 직후에도 효과가 잠시 이어졌어요. 자리로 돌아와 바로 메모하기 좋아요."},{"type":"point","num":3,"heading":"거창할 필요 없어요","body":"러닝이 아니라 가벼운 산책이면 충분해요. 실내를 천천히 걷는 것도 도움이 돼요."},{"type":"point","num":4,"heading":"이렇게 써보세요","body":"막히면 5~10분 걷기 → 떠오른 생각 바로 적기. 회의 직전에도 좋아요."},{"type":"summary","heading":"막혔을 때 이 순서","items":["자리에서 일어나기","5~10분 가볍게 걷기","걷는 중·직후 아이디어 메모","자리로 돌아와 정리"]},{"type":"cta","main":"다음에 막히면 저장해둔 이걸 꺼내보세요","sub":"맨날 책상에만 있는 동료 태그 👀"}],"caption":"아이디어가 막힐수록 책상에 더 붙어 있게 되죠. 그런데 한 연구에 따르면 가벼운 걷기가 창의적 발상을 끌어올리고, 그 효과는 멈춘 직후에도 잠시 이어졌다고 해요. 다음에 막히면 5분만 걸어보세요. 저장해두면 막힐 때 바로 꺼내볼 수 있어요. (출처: 실제 게시 시 정확한 출처로 교체)","hashtags":["#창의력","#아이디어","#기획자","#직장인꿀팁","#생산성","#걷기","#브레인스토밍"],"cover_image_prompt":"minimal editorial illustration, flat with subtle paper grain texture, limited palette of warm off-white background with a single coral accent color, generous negative space, calm modern mood, soft even lighting; simple footprints leading toward a small lightbulb shape as a metaphor for ideas sparked by walking, composition leaving empty space at the top for text overlay; no text, no letters, no logos, no watermark, no glossy 3d, no rainbow gradient, no busy background, no generic corporate clipart, not oversaturated, no real identifiable person."}"""
        )
    );
}
