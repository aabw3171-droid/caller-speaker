export default async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") return res.status(204).end();
  if (req.method !== "POST") return res.status(405).json({ error: "Method not allowed" });

  const key = process.env.OPENAI_API_KEY;
  if (!key) return res.status(503).json({ error: "AI service is not configured" });

  const text = typeof req.body?.text === "string" ? req.body.text.trim() : "";
  if (!text || text.length > 1500) {
    return res.status(400).json({ error: "text is required and must be 1-1500 characters" });
  }

  // Best-effort per-instance abuse control; configure provider-level limits as well.
  const now = Date.now();
  const ip = String(req.headers["x-forwarded-for"] || "unknown").split(",")[0].trim();
  globalThis.__assistantRate ??= new Map();
  const entry = globalThis.__assistantRate.get(ip) || { start: now, count: 0 };
  if (now - entry.start > 60_000) { entry.start = now; entry.count = 0; }
  entry.count += 1;
  globalThis.__assistantRate.set(ip, entry);
  if (entry.count > 12) return res.status(429).json({ error: "تم تجاوز عدد الطلبات، حاول بعد دقيقة" });

  try {
    const upstream = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${key}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: "gpt-4.1-mini",
        instructions: "أنت المساعد الصوتي الشخصي على هاتف أندرويد. افهم العامية المصرية الطبيعية والأخطاء الإملائية والصوتية. أجب بالعربية المصرية الواضحة وباختصار مناسب للنطق الصوتي. لا تدّع تنفيذ اتصال أو فتح تطبيق أو تغيير إعدادات؛ التطبيق ينفذ أوامر الهاتف المعروفة محلياً. إذا طلب المستخدم أمراً هاتفياً غير مدعوم، وضّح ذلك واقترح صياغة أمر مدعوم. لا تستخدم تنسيق Markdown أو قوائم طويلة إلا عند الحاجة.",
        input: text,
        max_output_tokens: 220
      })
    });
    const data = await upstream.json();
    if (!upstream.ok) {
      return res.status(upstream.status >= 500 ? 502 : upstream.status)
        .json({ error: data?.error?.message || "تعذر الحصول على رد الذكاء الاصطناعي" });
    }
    const answer = (data.output || [])
      .filter(item => item.type === "message")
      .flatMap(item => item.content || [])
      .filter(item => item.type === "output_text")
      .map(item => item.text)
      .join("\n").trim();
    if (!answer) return res.status(502).json({ error: "لم يصل رد نصي من الذكاء الاصطناعي" });
    return res.status(200).json({ reply: answer });
  } catch (_) {
    return res.status(502).json({ error: "تعذر الاتصال بخدمة الذكاء الاصطناعي" });
  }
}
