#include "input/api/Controller.h"
#include "Cafe/GameProfile/GameProfile.h"
#include "config/CemuConfig.h"
#include "WindowSystem.h"

ControllerBase::ControllerBase(std::string_view uuid, std::string_view display_name)
	: m_uuid{uuid}, m_display_name{display_name}
{
}

inline void apply_axis_button(ControllerButtonState& buttons, const glm::vec2& axis, int flag)
{
	if (axis.x < -ControllerState::kAxisThreshold)
		buttons.SetButtonState(flag + (kAxisXN - kAxisXP), true);
	else if (axis.x > ControllerState::kAxisThreshold)
		buttons.SetButtonState(flag, true);

	if (axis.y < -ControllerState::kAxisThreshold)
		buttons.SetButtonState(flag + 1 + (kAxisXN - kAxisXP), true);
	else if (axis.y > ControllerState::kAxisThreshold)
		buttons.SetButtonState(flag + 1, true);
}

const ControllerState& ControllerBase::update_state()
{
	if (!m_is_calibrated)
		calibrate();

	ControllerState result = raw_state();

	// ignore default buttons
	result.buttons.UnsetButtons(m_default_state.buttons);
	// apply deadzone and range and ignore default axis values
	auto settings = get_settings();
	apply_axis_setting(result.axis, m_default_state.axis, settings.axis);
	apply_axis_setting(result.rotation, m_default_state.rotation, settings.rotation);
	apply_axis_setting(result.trigger, m_default_state.trigger, settings.trigger);

	apply_axis_button(result.buttons, result.axis, kAxisXP);
	apply_axis_button(result.buttons, result.rotation, kRotationXP);
	apply_axis_button(result.buttons, result.trigger, kTriggerXP);

	/*
// positive values
	kAxisXP,
	kAxisYP,

	kRotationXP,
	kRotationYP,

	kTriggerXP,
	kTriggerYP,

	// negative values
	kAxisXN,
	kAxisYN,

	kRotationXN,
	kRotationYN,

	kTriggerXN,
	kTriggerYN,
	 */

	WindowSystem::CaptureInput(result, m_last_state);

	m_last_state = std::move(result);
	return m_last_state;
}

void ControllerBase::apply_axis_setting(glm::vec2& axis, const glm::vec2& default_value,
                                        const AxisSetting& setting) const
{
	// On Android/Device inputs rest axes are strictly 0; ignore spurious non-zero calibration offsets
	const bool ignoreDefaultOffset = (api() == InputAPI::Android || api() == InputAPI::Device);
	const glm::vec2 baseDefault = ignoreDefaultOffset ? glm::vec2{0.0f, 0.0f} : default_value;

	constexpr float kMaxValue = 1.0f + ControllerState::kMinAxisValue;
	float effectiveDeadzone = setting.deadzone;
	if (g_current_game_profile && g_current_game_profile->GetStickDeadzone().has_value())
	{
		effectiveDeadzone = std::clamp(g_current_game_profile->GetStickDeadzone().value() / 100.0f, 0.0f, 0.90f);
	}
	else if (api() == InputAPI::Android || api() == InputAPI::Device)
	{
		// Safe radial deadzone floor (10%) eliminates stick drift in Watch Dogs and worn handheld sticks
		effectiveDeadzone = std::max(effectiveDeadzone, 0.10f);
	}

	if (effectiveDeadzone < 1.0f)
	{
		if (axis.x < baseDefault.x)
			axis.x = (axis.x - baseDefault.x) / (kMaxValue + baseDefault.x);
		else
			axis.x = (axis.x - baseDefault.x) / (kMaxValue - baseDefault.x);

		if (axis.y < baseDefault.y)
			axis.y = (axis.y - baseDefault.y) / (kMaxValue + baseDefault.y);
		else
			axis.y = (axis.y - baseDefault.y) / (kMaxValue - baseDefault.y);

		const float len = length(axis);
		if (len > effectiveDeadzone)
		{
			// Smooth continuous Scaled Radial Dead Zone: [deadzone..1.0] -> [0.0..1.0], no orthogonal drift injection
			const float denom = std::max(1.0f - effectiveDeadzone, 0.01f);
			const float scaledMag = std::clamp((len - effectiveDeadzone) / denom, 0.0f, 1.0f) * setting.range;
			axis = (axis / len) * std::min(scaledMag, 1.0f);
			return;
		}
	}

	axis = {0.0f, 0.0f};
}

bool ControllerBase::operator==(const ControllerBase& c) const
{
	return api() == c.api() && uuid() == c.uuid();
}

float ControllerBase::get_axis_value(uint64 button) const
{
	if (m_last_state.buttons.GetButtonState(button))
	{
		if (button <= kButtonNoneAxisMAX || !has_axis())
			return 1.0f;

		switch (button)
		{
		case kAxisXP:
		case kAxisXN:
			return std::abs(m_last_state.axis.x);
		case kAxisYP:
		case kAxisYN:
			return std::abs(m_last_state.axis.y);

		case kRotationXP:
		case kRotationXN:
			return std::abs(m_last_state.rotation.x);
		case kRotationYP:
		case kRotationYN:
			return std::abs(m_last_state.rotation.y);

		case kTriggerXP:
		case kTriggerXN:
			return std::abs(m_last_state.trigger.x);
		case kTriggerYP:
		case kTriggerYN:
			return std::abs(m_last_state.trigger.y);
		}
	}

	return 0;
}

const ControllerState& ControllerBase::calibrate()
{
	m_default_state = raw_state();
	m_is_calibrated = is_connected();
	return m_default_state;
}


std::string ControllerBase::get_button_name(uint64 button) const
{
	switch (button)
	{
	case kButtonZL: return "ZL";
	case kButtonZR: return "ZR";

	case kButtonUp: return "DPAD-Up";
	case kButtonDown: return "DPAD-Down";
	case kButtonLeft: return "DPAD-Left";
	case kButtonRight: return "DPAD-Right";

	case kAxisXP: return "X-Axis+";
	case kAxisYP: return "Y-Axis+";

	case kAxisXN: return "X-Axis-";
	case kAxisYN: return "Y-Axis-";

	case kRotationXP: return "X-Rotation+";
	case kRotationYP: return "Y-Rotation+";

	case kRotationXN: return "X-Rotation-";
	case kRotationYN: return "Y-Rotation-";

	case kTriggerXP: return "X-Trigger+";
	case kTriggerYP: return "Y-Trigger+";

	case kTriggerXN: return "X-Trigger-";
	case kTriggerYN: return "y-Trigger-";
	}

	return fmt::format("Button {}", (uint64)button);
}

ControllerBase::Settings ControllerBase::get_settings() const
{
	std::scoped_lock lock(m_settings_mutex);
	return m_settings;
}

void ControllerBase::set_settings(const Settings& settings)
{
	std::scoped_lock lock(m_settings_mutex);
	m_settings = settings;
}

void ControllerBase::set_axis_settings(const AxisSetting& settings)
{
	std::scoped_lock lock(m_settings_mutex);
	m_settings.axis = settings;
}

void ControllerBase::set_rotation_settings(const AxisSetting& settings)
{
	std::scoped_lock lock(m_settings_mutex);
	m_settings.rotation = settings;
}

void ControllerBase::set_trigger_settings(const AxisSetting& settings)
{
	std::scoped_lock lock(m_settings_mutex);
	m_settings.trigger = settings;
}

void ControllerBase::set_rumble(float rumble)
{
	std::scoped_lock lock(m_settings_mutex);
	m_settings.rumble = rumble;
}

void ControllerBase::set_use_motion(bool state)
{
	std::scoped_lock lock(m_settings_mutex);
	m_settings.motion = state;
}
