#pragma once
#include <cmath>
#include "../../game/game.h"
#include "../../game/util.h"
#include "../../main.h"
#include "../../settings.h"

extern CSettings* pSettings;

class VoiceButton : public Button
{
public:
	VoiceButton() : Button("TALK", UISettings::fontSize() / 2) {
		m_recording = false;
		m_texture_micro_on = (RwTexture*)LoadTextureFromDB("samp", "voiceactive");
		m_texture_micro_off = (RwTexture*)LoadTextureFromDB("samp", "voicepassive");
	}

	virtual void draw(ImGuiRenderer* renderer) override
	{
		if(!pSettings->Get().bVoiceChatEnable) return;

		if (countdown > 0 && recording() == 1) countdown--;
		if (countdown == 0 && recording() == 1) setRecording(0);

		ImDrawList* dl = renderer->drawList();
		if (!dl) {
			renderer->drawImage(absolutePosition(), absolutePosition() + size(),
				recording() ? m_texture_micro_on->raster : m_texture_micro_off->raster);
			return;
		}

		const ImVec2 pos = absolutePosition();
		const ImVec2 sz = size();
		const ImVec2 center(pos.x + sz.x * 0.5f, pos.y + sz.y * 0.5f);
		const float radius = (sz.x < sz.y ? sz.x : sz.y) * 0.46f;
		const bool active = recording();
		const float t = (float)ImGui::GetTime();
		const float pulse = active ? (0.5f + 0.5f * sinf(t * 7.5f)) : 0.0f;

		// Palette Monarca: Obsidian glass + Royal Gold (idle) / Emerald Neon (talking)
		const ImU32 colOuterGlow = active
			? ImGui::GetColorU32(ImVec4(0.13f, 0.90f, 0.55f, 0.22f + 0.16f * pulse))
			: ImGui::GetColorU32(ImVec4(0.79f, 0.55f, 0.24f, 0.16f));
		const ImU32 colOuterRim = active
			? ImGui::GetColorU32(ImVec4(0.16f, 0.92f, 0.58f, 0.95f))
			: ImGui::GetColorU32(ImVec4(0.84f, 0.62f, 0.30f, 0.95f));
		const ImU32 colInnerRim = active
			? ImGui::GetColorU32(ImVec4(0.55f, 1.00f, 0.78f, 0.85f))
			: ImGui::GetColorU32(ImVec4(0.95f, 0.84f, 0.64f, 0.75f));
		const ImU32 colBgOuter = ImGui::GetColorU32(ImVec4(0.04f, 0.06f, 0.08f, 0.88f));
		const ImU32 colBgInner = active
			? ImGui::GetColorU32(ImVec4(0.05f, 0.14f, 0.11f, 0.84f))
			: ImGui::GetColorU32(ImVec4(0.07f, 0.09f, 0.13f, 0.84f));
		const ImU32 colIcon = ImGui::GetColorU32(ImVec4(0.97f, 0.96f, 0.94f, 1.00f));
		const ImU32 colWave = ImGui::GetColorU32(ImVec4(0.30f, 0.96f, 0.65f, 0.65f + 0.35f * pulse));

		// 1) Soft ambient outer glow + pulsing halo when active
		dl->AddCircleFilled(center, radius * (1.12f + 0.06f * pulse), colOuterGlow, 48);
		if (active) {
			dl->AddCircle(center, radius * (1.06f + 0.08f * pulse),
				ImGui::GetColorU32(ImVec4(0.18f, 0.94f, 0.60f, 0.45f * (1.0f - pulse))), 48, radius * 0.05f);
		}

		// 2) Obsidian dark glass badge
		dl->AddCircleFilled(center, radius, colBgOuter, 48);
		dl->AddCircleFilled(center, radius * 0.87f, colBgInner, 48);

		// 3) Luxury metallic double border ring
		dl->AddCircle(center, radius, colOuterRim, 48, radius * 0.065f);
		dl->AddCircle(center, radius * 0.86f, colInnerRim, 48, radius * 0.035f);

		// 4) Crisp vector studio microphone icon
		const float capW = radius * 0.24f;
		const float capH = radius * 0.34f;
		const float capTop = center.y - radius * 0.42f;
		const float capBot = capTop + capH * 1.45f;
		dl->AddRectFilled(
			ImVec2(center.x - capW, capTop),
			ImVec2(center.x + capW, capBot),
			colIcon, capW);

		// U-shaped cradle arc around lower microphone capsule
		const float cradleR = radius * 0.36f;
		const ImVec2 cradleCenter(center.x, capBot - capW * 0.65f);
		const float stroke = radius * 0.075f;
		dl->PathClear();
		dl->PathArcTo(cradleCenter, cradleR, 0.10f, 3.04f, 24);
		dl->PathStroke(colIcon, false, stroke);

		// Stand stem + base
		const float stemTop = cradleCenter.y + cradleR;
		const float stemBot = center.y + radius * 0.48f;
		dl->AddLine(ImVec2(center.x, stemTop), ImVec2(center.x, stemBot), colIcon, stroke);
		dl->AddLine(ImVec2(center.x - radius * 0.22f, stemBot), ImVec2(center.x + radius * 0.22f, stemBot), colIcon, stroke);

		// 5) Animated sound-wave arcs on both sides when talking
		if (active) {
			const float waveY = center.y - radius * 0.05f;
			dl->PathClear();
			dl->PathArcTo(ImVec2(center.x, waveY), radius * 0.56f, -0.58f, 0.58f, 16);
			dl->PathStroke(colWave, false, radius * 0.055f);

			dl->PathClear();
			dl->PathArcTo(ImVec2(center.x, waveY), radius * 0.56f, 3.14159f - 0.58f, 3.14159f + 0.58f, 16);
			dl->PathStroke(colWave, false, radius * 0.055f);
		}
	}

	void touchPopEvent() override
	{
		countdown = 500;
		setRecording(0);
	}

	void touchPushEvent() override
	{
		setRecording(1);
		countdown = 500;
	}

	void setRecording(bool recording)
	{
		if (recording == 1) countdown = 200;
		m_recording = recording;
		this->setCaptionColor(m_recording ? ImColor(0.20f, 0.94f, 0.60f) : ImColor(1.0f, 1.0f, 1.0f));
	}

	bool recording() const { return m_recording; }

private:
	bool m_recording;
	RwTexture* m_texture_micro_on;
	RwTexture* m_texture_micro_off;
public:
	int countdown = 1000;
};
